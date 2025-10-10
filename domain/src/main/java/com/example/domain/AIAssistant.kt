//package com.example.domain
//import ai.koog.prompt.dsl.prompt
//import ai.koog.prompt.executor.clients.LLMClient
//import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
//import ai.koog.prompt.executor.clients.openai.OpenAIModels
//import ai.koog.prompt.llm.LLModel
//import kotlinx.coroutines.runBlocking
//
//// users should be able to construct AIAssistants
//class AIAssistant (private val openAIKey: String){
//    private val client: LLMClient
//    private val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano
//
//    // throws exception if invalid API key
//    // TODO: change to have client made via dependency injection
//    // TODO: move API_KEY verification outside of constructor for easier mocking
//    init {
//        client = OpenAILLMClient(apiKey = openAIKey)
//        runBlocking {
//            if (!verifyOpenAIKey()) {
//                throw Exception("API key invalid!")
//            }
//        }
//    }
//
//    suspend fun verifyOpenAIKey(): Boolean {
//        val prompt = prompt("test") {
//            user("Hi")
//        }
//
//        try {
//            val response = client.execute(prompt, model)
//        } catch (e : Exception) {
//            println(e.message)
//            return false;
//        }
//
//        return true;
//    }
//
//    fun recommendEvent(trip: Trip) : Event {
//        // TODO: prompt LLM to recommend an event that fits with current trip schedule
//        // parse output and construct event from recommendation
//        return Event()
//    }
//}