package app.linksheet.feature.engine.core

import app.linksheet.feature.engine.core.context.DefaultEngineRunContext
import app.linksheet.feature.engine.core.context.EngineRunContext
import app.linksheet.feature.engine.core.fetcher.ContextResultId
import app.linksheet.feature.engine.core.fetcher.FetchResult
import app.linksheet.feature.engine.core.fetcher.LinkFetcher
import app.linksheet.feature.engine.core.rule.PostProcessorInput
import app.linksheet.feature.engine.core.rule.PostProcessorRule
import app.linksheet.feature.engine.core.rule.PreProcessorInput
import app.linksheet.feature.engine.core.rule.PreProcessorRule
import app.linksheet.feature.engine.core.rule.Rule
import app.linksheet.feature.engine.core.rule.RuleInput
import app.linksheet.feature.engine.core.step.AfterStepRule
import app.linksheet.feature.engine.core.step.BeforeStepRule
import app.linksheet.feature.engine.core.step.EngineStep
import app.linksheet.feature.engine.core.step.EngineStepId
import app.linksheet.feature.engine.core.step.InPlaceStep
import app.linksheet.feature.engine.core.step.SkipStep
import app.linksheet.feature.engine.core.step.StepEnd
import app.linksheet.feature.engine.core.step.StepResult
import app.linksheet.feature.engine.core.step.StepRule
import app.linksheet.feature.engine.core.step.StepRuleInput
import app.linksheet.feature.engine.core.step.StepRuleResult
import app.linksheet.feature.engine.core.step.StepStart
import fe.composekit.mozilla.components.support.base.log.logger.Logger
import fe.std.uri.StdUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.plus

class LinkEngine(
    private val steps: List<EngineStep<*>>,
    private val rules: List<Rule<*, *>> = emptyList(),
    private val fetchers: List<LinkFetcher<*>> = emptyList(),
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val logger = Logger("LinkEngine")
    private val scope = CoroutineScope(dispatcher) + CoroutineName("LinkEngine") + CoroutineExceptionHandler { _, e ->
        println(e)
    }
    private val preProcessorRules = rules.filterIsInstance<PreProcessorRule>()
    private val postProcessorRules = rules.filterIsInstance<PostProcessorRule>()

    context(context: EngineRunContext)
    private suspend inline fun <I : StepRuleInput, R : StepRuleResult, reified SR : StepRule<I, R>> findStepRule(
        stepId: EngineStepId,
        input: I,
    ): R? {
        // TODO: If we only ever have BeforeRule/AfterRule, these can be filtered before and stored
        val filteredRules = rules
            .asSequence()
            .filterIsInstance<SR>()
            .filter { stepId in it.steps }
            .asIterable()
        return processRules(filteredRules, input)
    }

    context(context: EngineRunContext)
    private suspend inline fun <I : RuleInput, R : EngineResult, reified SR : Rule<I, R>> processRules(
        filteredRules: Iterable<SR>,
        input: I,
    ): R? {
        for (rule in filteredRules) {
            logger.debug { "Checking rule $rule with input $input" }
            val result = rule.checkRule(input)
            logger.debug { "Rule result is $result" }
            if (result == null) continue
            return result
        }

        return null
    }

    private val _events = MutableStateFlow<StepRuleInput?>(null)
    val events = _events.asStateFlow()

    private fun emitEvent(event: StepRuleInput) {
        logger.debug { "Emitting event $event" }
        _events.tryEmit(event)
    }

    private suspend fun <R : StepResult> runStep(
        context: EngineRunContext,
        step: EngineStep<R>,
        url: StdUrl,
    ): Pair<Boolean, StdUrl> {
        val result = context(context) { step.runStep(url) }
        val hasNewUrl = result != null && result.url != url

        if (!hasNewUrl) return false to url
        return true to result.url
    }

    context(context: EngineRunContext)
    private suspend fun processSteps(
        url: StdUrl,
        depth: Int = 0,
    ): EngineResult = coroutineScope scope@{
        var mutUrl = url
        for (step in steps) {
            if (!isActive) break
            if (!step.enabled()) continue
            val stepStart = StepStart(depth, step, mutUrl)
            val beforeStepResult =
                findStepRule<StepStart<*>, StepRuleResult, BeforeStepRule>(step.id, stepStart)
            if (beforeStepResult is SkipStep) continue

            emitEvent(stepStart)
            val (hasNewUrl, resultUrl) = runStep(context, step, mutUrl)

            val stepEnd = StepEnd(depth, step, url, hasNewUrl, resultUrl)
            val afterStepResult =
                findStepRule<StepEnd<*>, StepRuleResult, AfterStepRule>(step.id, stepEnd)
            if (afterStepResult is SkipStep) continue

            emitEvent(stepEnd)
            if (!hasNewUrl) continue

            if (step !is InPlaceStep) return@scope processSteps(resultUrl, depth + 1)
            mutUrl = resultUrl
        }

        UrlEngineResult(mutUrl)
    }

    context(context: EngineRunContext)
    private suspend fun process(
        url: StdUrl,
    ): EngineResult = coroutineScope scope@{
        val preResult = processRules(preProcessorRules, PreProcessorInput(url))
        if (preResult != null) return@scope preResult

        val result = processSteps(url, 0)
        val resultUrl = (result as? UrlEngineResult)?.url ?: url

        val postResult = processRules(postProcessorRules, PostProcessorInput(resultUrl, url))
        if (postResult != null) return@scope postResult
        result
    }

    fun fetch(
        resultUrl: StdUrl,
        context: EngineRunContext
    ) = flow {
        suspend fun <T : FetchResult> CoroutineScope.runFetcher(fetcher: LinkFetcher<T>) {
            if (!fetcher.enabled()) return
            logger.debug { "Fetching $fetcher" }
            if (!context.confirm(fetcher.id)) return

            val deferred = async { fetcher.fetch(resultUrl) }
            val handle = FetchHandle(fetcher.id) { deferred.cancel() }
            emit(handle)

            var result: FetchResult? = null
            try {
                result = deferred.await()
            } catch (e: CancellationException) {
                ensureActive()
                logger.error("Failed to cancel", e)
            }

            context.put(fetcher.id, result)
            emit(null)
        }

        coroutineScope scope@{
            for (fetcher in fetchers) {
                if (!isActive) break
                runFetcher(fetcher)
            }
        }
    }

    suspend fun process(
        url: StdUrl,
        context: EngineRunContext = DefaultEngineRunContext()
    ): ContextualEngineResult = coroutineScope scope@{
        context(context) {
            val result = process(url)
            context to result
            // TODO: Reworked due to #634 -- needs some more work to clearly differentiate between "processing"
            //  and "fetching" and everything that might happen in between (for example, we might not want to
            //  fetch anything if an app is set to auto-open anyway)

//            if (result is UrlEngineResult) {
//                fetch(result.url)
//            }
//            val sealedContext = context.seal()
//            sealedContext to result
        }
    }
}

class FetchHandle(
    val id: ContextResultId<FetchResult>,
    val cancel: () -> Unit
)
