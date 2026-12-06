# YEEZKI group leaderboard

From the game-client directory, start the server with Java 21 and Gradle.

```powershell
$env:YEEZKI_GROUP_CODE = 'choose-your-group-code'
.\gradlew.bat :leaderboard-server:run
```

The local game uses `http://localhost:8080` by default. For shared play, run one server behind an HTTPS reverse proxy. Configure `YEEZKI_BIND` and `PORT` to suit the host. Set `YEEZKI_SCORE_FILE` to a file on persistent storage and create its parent directory before starting. Give each player the HTTPS URL as `YEEZKI_LEADERBOARD_URL` (or JVM property `finpro.leaderboardUrl`). Share the group code with players who can submit scores.

Enable **Ranked** on the character selection screen. Results are sorted by elapsed wall-clock time and stored separately for solo and co-op. Anyone with the server URL can read the board. The group code protects submissions, and scores rely on trust in the game client.
