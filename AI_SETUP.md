# AI_SETUP.md - enabling the cloud AI assistant (optional)

WattWise AI runs fully offline by default. The energy assistant answers from
your own data (local mode). To let it call a cloud LLM instead:

1. Create a file `local.properties` in the `04_Android_App` folder
   (it is git-ignored - never commit a key):

       AI_API_KEY=sk-...your-openai-key...

2. Rebuild the app:

       .\gradlew.bat assembleDebug

3. `AiClient.isConfigured()` becomes true and the assistant sends questions
   to the cloud model, labelling the answer "(from cloud AI)". If the call
   fails for any reason, the assistant falls back to the local engine and
   tells you so.

The endpoint and model are set in `AiClient.java` (any OpenAI-compatible
Chat Completions API; currently OpenRouter with a Llama model). Change them
if you use another provider.

No key is ever hardcoded in the source. Without a key the app stays in
honest "local mode" and `isConfigured()` returns false.