# Contributing to Jaila.Ai

Thanks for wanting to help. You don't need Android Studio or a powerful computer: GitHub builds the app for you.

## Ways to help

- Report a bug or suggest an idea in [Issues](https://github.com/michaelkilong/Jaila/issues).
- Test the app on your phone and tell us the model, Android version and RAM.
- Fix a bug or build a feature.

Ideas we would welcome:

- Share a separated track to another app.
- Rename a song in the list.
- Show the time remaining while separating.
- Make separation faster on low-RAM phones.

For anything big, open an issue first so we can agree on it before you spend time.

## Making a change

1. Fork the repo and create a branch from `main`.
2. Edit the code. The GitHub web editor is enough.
3. In your fork, open **Actions**, enable workflows, and run **Android CI** on your branch. It also runs when you open a pull request.
4. Download `jaila-ai` from the run's artifacts and try the APK on a phone (Android 10 or newer, arm64). Your build has a different signing key, so uninstall the official app first.
5. Open a pull request. Say what changed, why, and what you tested it on.

The build downloads the model by itself, so you don't need to add any files or variables.

## Project layout

Code is in `app/src/main/java/com/eimemes/jaila/`:

| Folder | What is in it |
|---|---|
| `ui` | Screens (Jetpack Compose) |
| `audio` | Reading and processing audio |
| `separation` | Running the model (ONNX Runtime) |
| `service` | The background separation job |
| `data` | Settings, song list, reports |
| `export` | Saving the separated tracks |

## Guidelines

- Keep changes small: one fix or feature per pull request.
- The app must still work on a 2 GB phone.
- Keep the design compact, with short and plain wording.
- No analytics, tracking or ads. Songs never leave the phone.
- Don't add songs or other copyrighted material to the repo.
- Leave the version number and `CHANGELOG.md` alone. The maintainer updates them at release.

## License

Jaila.Ai is licensed under [Apache 2.0](LICENSE). By contributing, you agree that your work is released under the same license.
