# Releasing SCRUM

SCRUM follows Java: a release every six months, shortly after the new Java in March and September. The
[Java watch](../.github/workflows/java-watch.yml) workflow opens an issue when a new Java is out. Dependabot proposes
library updates every month.

**Which Java?** SCRUM is built for the latest LTS (`maven.compiler.release` in `pom.xml`), so that it runs on every
Java from there on. The CI also tests on the newest Java, and on an early version of the next one. That last job may fail:
it shows in time what has to change.

**Whose Java?** The packages contain Eclipse Temurin, and a release stops when its signature is not right. The CI gets the
newest Java from Oracle, so that a problem at one supplier does not stop everything. Is there a security incident at
a supplier? Then do not release until you know which files are safe.

## Checklist

1. Add the new Java to `matrix.java` in [ci.yml](../.github/workflows/ci.yml), and raise the early version in `next-java`. Is it an LTS? Then also raise
   `maven.compiler.release`, the version in [release.yml](../.github/workflows/release.yml) and
   [release-mac.yml](../.github/workflows/release-mac.yml), and "Java 25" in the launchers, installers and docs.
2. Merge the Dependabot pull requests. Lombok usually needs an update for a new Java.
3. Check the default models in [team.properties](../resources/scrum/team.properties). Providers retire them often.
   With a model in Ollama, `SCRUM_LIVE_TESTS=true mvn test` also tries a real one.
4. Update [ROADMAP.md](../ROADMAP.md), and check that the documentation describes everything that changed. Run the examples in it.
5. Optional: start the *Release SDK* workflow by hand on GitHub. That is a dry run for Windows and Linux.
   *Mac package* without a version is the same for the Mac.
6. Run `release.bat 2.2.0`. It sets the version, builds, tests, commits, tags and, after your confirmation, pushes.
   The tag starts the workflow that publishes the release.
7. Try the install command from [SDK-INSTALLATION.md](SDK-INSTALLATION.md) on a clean computer.
8. [mityjohn.com](https://mityjohn.com/apps/scrum-programming/) picks up the new version by itself the next morning.
   Sooner: `gh workflow run sync-releases.yml -R janvanwassenhove/mITyJohn`, and when that is done
   `gh workflow run deploy.yml -R janvanwassenhove/mITyJohn`.

9. Update winget and Homebrew, as described below.

A version with a suffix, such as `2.2.0-rc.1`, becomes a pre-release. The installers skip it unless you ask for it.

## Installers

The workflows make the setup wizard for Windows (Inno Setup, in `packaging/windows`), the `.deb` and `.rpm`
(`packaging/linux.sh`) and the `.pkg` (`packaging/macos.sh`). They install, run, upgrade and remove each one, and publish
nothing when that fails. The CI does the same for every pull request, except for the Mac.

They are not signed yet. The [code signing policy](CODE-SIGNING.md) is ready for the application to the
[SignPath Foundation](https://signpath.org/apply). After they accept SCRUM: send the `.exe` to SignPath in
[release.yml](../.github/workflows/release.yml), before the checksums are made
([how](https://docs.signpath.io/trusted-build-systems/github)), and change "not signed yet" in the README, the policy, the
installation guide, the release notes in that workflow and the website. For the `.pkg`, use `productsign` and `notarytool`
with an Apple certificate.

## winget and Homebrew

Every release has a `package-managers.zip` with files that are ready to use:

- **Homebrew:** copy `homebrew/scrum-language.rb` to the folder [Formula](../Formula) and open a pull request. This
  repository is also the Homebrew tap, so after the merge everyone gets the new version. It uses the Java of Homebrew.
- **winget:** not yet. Windows SmartScreen stops the setup wizard, because it is not signed: `winget install` shows a
  warning, and waits forever when nobody is there to answer it. Sign the setup wizard first; the
  [SignPath Foundation](https://signpath.org) does that for free for open source projects that it accepts. Then send the
  `winget` folder as a pull request to [microsoft/winget-pkgs](https://github.com/microsoft/winget-pkgs), in
  `manifests/j/janvanwassenhove/SCRUM/<version>`. Microsoft reviews it, and asks you to sign its contributor agreement.

The [Package managers](../.github/workflows/package-managers.yml) workflow installs, runs and removes the release with
Homebrew on Linux and macOS, and checks the winget manifest. It starts when the formula changes.

Do not mention winget in the installation guide before it works.

## The Mac package

The release does not wait for a Mac, because GitHub sometimes has none available. After publishing, the
[Mac package](../.github/workflows/release-mac.yml) workflow builds the `.tar.gz` and the `.pkg`, adds them to the release with
their checksums, and removes the sentence about it from the release notes. Until then the installer uses the portable version
on a Mac, which needs Java.

Did it fail with *The job was not acquired by Runner*? Then there was no Mac. Try again later:

```bash
gh workflow run release-mac.yml -f version=2.2.0
```

## When something goes wrong

Did the workflow fail before *publish*? Then nothing is public. Fix it on master, move the tag and push it again:

```bash
git tag -fa v2.2.0 -m "SCRUM 2.2.0"
git push --force origin v2.2.0
```

Is a published release broken? Mark it as a pre-release on GitHub, so that the installers use the previous one, and
release a new patch version.
