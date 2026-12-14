# Application error codes

The API returns errors as RFC 9457 problem details (`application/problem+json`).

| Condition | Status | Body |
| --- | --- | --- |
| Invalid field | 400 | Problem detail. `detail` contains the field and the message (`instructions must not be blank`) |
| Malformed or missing JSON | 400 | `Request body is missing or malformed` |
| Invalid path or page value (`id=abc`) | 400 | `Invalid value for 'id'` |
| Framework `IllegalArgumentException` | 400 | Fixed text `Bad request`. The original message is written to the log only |
| Recipe does not exist | 404 | `Recipe not found with id: {id}` |
| Stale update or delete | 409 | `Recipe was modified concurrently with id: {id}` |
| Wrong HTTP method | 405 | Spring's own problem detail |
| Wrong `Content-Type` | 415 | Spring's own problem detail |
| Unexpected failure | 500 | `Unexpected error. Quote reference {errorId} when reporting it.` The cause is written to the log only |

