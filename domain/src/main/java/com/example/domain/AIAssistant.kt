package com.example.domain
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.llm.LLModel
import kotlinx.coroutines.runBlocking

class AIAssistant (val client: LLMClient){
   private val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano

    companion object {
        // should be run before passing LLMClient to AIAssistant constructor
       suspend fun verifyOpenAIKey(openAIKey: String): Boolean {
           val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano
           val client = OpenAILLMClient(apiKey = openAIKey)

           val prompt = prompt("test") {
               user("Hi")
           }

           try {
               val response = client.execute(prompt, model)
           } catch (e : Exception) {
               println(e.message)
               return false;
           }

           return true;
       }
    }

   fun recommendEvent(trip: Trip): Array<String> {
       // TODO: prompt LLM to recommend an event that fits with current trip schedule
       // parse output and construct event from recommendation
       return arrayOf()
   }
}

// maybe add Model into constructor of AIAssistant
//

