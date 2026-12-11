# Date A Live: talk and gift timer settings

How long you wait before you can talk to the same spirit again, and before she takes another gift, are now settings.

## Install

Copy `src/` over your project (6 files are replaced). Start the game once, and `config/datealive-common.toml` gets two new sections:

```toml
[talks]
    # Seconds before you can talk to the same spirit again. 0 = no wait. 600 = 10 minutes.
    # Date talks and Demon King rescue talks never wait.
    cooldownSeconds = 600

[gifts]
    # Seconds before the same spirit takes another gift. 0 = no wait. 600 = 10 minutes.
    # For a player who is a spirit, this is also how long before she can be asked out again.
    cooldownSeconds = 600
```

- `0` switches that timer off.
- Any other number is the wait in seconds (up to 86400, one day). The default, 600, is the old 10 minutes.
- The dating menu shows the wait in seconds when it's under a minute ("Talk again in 45 s", "Gift again in 45 s"), otherwise in
  minutes ("10 min").
- If you try too early, the message says how long is left, for example "She doesn't want any more gifts right now. Try again in 45 s."
- The talk timer works for scripted and AI talks.

Changed files: `DateALiveConfig`, `TalkService`, `ProcessGiftPayload`, `PayloadChecks`, `DatingAndSealingSystem`, `DatingMainScreen`.
