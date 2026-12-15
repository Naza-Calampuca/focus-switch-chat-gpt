# Build Focus Switch on GitHub

Push the project to a private GitHub repository with `main` as its default branch. The workflow builds the APK, runs the classifier unit tests, and verifies its Android signature.

After a successful build and emulator check, open your repository’s **Releases** page, select **Focus Switch 0.1.1**, and download **Focus-Switch-v0.1.1.apk** under **Assets**. This link opens the APK directly. You can also open **Actions → Build Focus Switch APK** and download the latest APK as a ZIP from the run’s **Artifacts** section. On a private repository, sign in to GitHub on the phone using an account with access.

This initial release uses the GitHub runner’s debug key. Independent runner builds can have different keys. Use a stable signing key before distributing updates intended to preserve settings.

For Galaxy A17 installation, Accessibility permission, and widget setup, see [WINDOWS-SETUP.md](WINDOWS-SETUP.md#3-install-and-enable-protection-on-the-galaxy-a17). The Windows-specific build steps are optional when building on GitHub.
