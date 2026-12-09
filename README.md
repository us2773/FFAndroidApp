# Android app

## API connection

Set `api.baseUrl` in the Git-ignored `local.properties` on each development machine. Use the server's HTTP(S) base URL without an endpoint path. Do not commit the address or a generated APK to GitHub. The configured address is embedded in the APK.

The debug build permits HTTP for the lab server; release builds require HTTPS. `SampleAnalysisApi().analyze(delaySeconds)` calls the sample API on an IO dispatcher, accepts a delay from 0 to 300 seconds, and returns a typed result or an HTTP, network, or response parsing error. It does not connect to a screen. The server must run in real mode with the sample measurement prepared.
