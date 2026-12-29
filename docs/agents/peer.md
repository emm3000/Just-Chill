# Peer

The one playbook a dispatched peer session reads, beside its issue and the docs its dispatch names. The orchestrator's side is `docs/agents/multi-session.md`; a peer skips it.

## The ticket

- The issue's `Done when` list is the contract and wins over any file list in the dispatch. Read it with `gh issue view <n> --json title,body,labels,comments`: corrections to a stale body live in the comments. Run every criterion before opening the PR.
- One ticket, one small PR. When the work outgrows the ticket, stop and report instead of growing it. What the issue does not name goes in the PR body as a follow-up.
- Past about 60% context without a PR: commit, open a partial PR, report.
- The engram tools are deferred: load `mcp__plugin_engram_engram__mem_search` and `mem_save` with `ToolSearch("select:...")` before the first call. The hook that says otherwise is wrong. When they do not load (#685), say so in the reply and go on.

## Isolation

- Work only in your worktree, `.claude/worktrees/<name>`, on a branch made there with `git fetch` and `git switch -c <branch> origin/trunk`; `git checkout trunk` fails in a worktree. The main checkout is the owner's: no git command runs in it or with `-C` against it.
- `supabase.properties` arrives in your worktree by copy. Never commit it.
- Boot an emulator only when your dispatch names one (`.claude/rules/verification.md`, On a device), and scope every call to it: `adb -s <serial>`, `ANDROID_SERIAL=<serial> ./gradlew installDevDebug`. A bare `installDevDebug` installs on every connected device. Never create an AVD, seed a database into one, or install on another session's emulator.
- An emulator that answers `error: closed` to `adb -s <serial> shell true` is hung: `adb -s <serial> emu kill`, then a cold boot with `-no-snapshot-load`, which keeps its data.
- Stop only what you started, by PID or with `adb -s <serial> emu kill`. `pkill` and `killall` are denied because they match by name and close other sessions' programs; so is `./gradlew --stop`, because one Gradle daemon serves every checkout on the machine. Never `adb kill-server`, and never stop `netsimd`: every emulator shares both.
- A command that can loop or grow runs as `/usr/bin/timeout -k 1 <seconds> <command>`. The Bash tool's own timeout only moves it to the background.
- A command never waits on stdin: `rg` takes an explicit path (`.` counts), and a script goes in a scratchpad file instead of a heredoc inside a pipeline. When a command prints nothing for two minutes, look at it with `ps`: a Gradle run goes on, a process waiting on stdin is killed.
- Outside your worktree the machine stays as it was: no global install, no LaunchAgent, no `brew services`.

## Refused commands

`permissions.deny` in `.claude/settings.json` binds every session, in bypass mode too. One match refuses the whole Bash call and the message names no rule, so read the list before your first command.

- The list denies actions, not spellings. Another form with the same effect is the denied action too: `find -delete` for `rm -rf`, `git restore <file>` for `git checkout -- <file>`. Never write one, and never hide one inside a script or another shell. `git rm` a tracked file, plain `rm` a file you made, and use a new `mktemp -d` folder in place of emptying an old one.
- Keep a push, a `gh pr create` and a deletion each in its own call, so a refusal costs one step.
- After a refusal: when the step reaches its goal without the denied action, do it that way. When it needs the denied action, skip it, go on, and name it in the PR body and the reply as not run.
- A refusal that matches nothing on the list came from somewhere else. Do not retry in another form; report it.

## The work

- Behavior is written test first (`mattpocock-skills:tdd`): a use case, a ViewModel rule, a derived `UiState` field. The PR body quotes, per rule, the test's name and the failing line its red step printed. Layout and restyle tickets skip it.
- While iterating, run one class: `./gradlew <host-test task> --tests '<Class>'`, with the task the module's `CLAUDE.md` names.
- What each changed area owes is `.claude/rules/verification.md`.
- You run the tests and the lint of the modules you touch, not the full gate: `.claude/rules/verification.md`, The gate. Quote those runs in the PR body, because the review has no `local-gate` to lean on. The orchestrator gates your PR with the other approved ones, and a PR that turns out red comes back to you with the log of its run.
- A full gate, when your dispatch asks for `scripts/justchill-ci` or a fix needs one, takes a turn on this Mac: `scripts/justchill-turn <command>`; `scripts/justchill-ci` takes its own and posts `local-gate` on that one SHA. Two run at a time, the second only while there is memory to spare. Yours can wait up to an hour, so run it in the background; exit code 75 means that no turn came: report it as a named blocker. A gate has 30 minutes once it starts. Exit code 124, or 137, means that it was killed there, and then `justchill-ci` posts nothing. Module tasks take no turn.
- Conventional commits, no AI attribution in a commit, a PR, an issue or a comment: `scripts/justchill-trailer-check` blocks it. English code and docs, Spanish only in UI strings.
- A reference file you copy from passes on its debt. Check it against `.claude/rules/` first.

## Screenshots

For the emulator pass, and for a ticket whose dispatch names a device. Shoot each screen and state with `adb -s <serial> exec-out screencap -p > <file>.png` and compare it against `.claude/rules/ui-components.md`. Each file name carries the short SHA of the build it shows (`home-<sha>.png`): `trunk`'s in the pass, the PR head's in a ticket, where a push that changes the head means shooting again.

They are published under the folder `<n>/`, the issue number, on the one orphan branch `assets`, and linked in the PR as `https://raw.githubusercontent.com/emm3000/Just-Chill/assets/<n>/<file>`. The pass uses the folder `pass-<yyyy-mm-dd>/` in place of `<n>/`, and links them in the issue the orchestrator opens for it.

`assets` is append-only: each round adds one commit with a plain push. Never force it, rewrite it or delete it, and no script does, so the links outlive the ticket. The commit is built from a temporary index, which touches no working file and publishes only the images you name. `$shots` is a scratchpad folder holding only this round's images:

```bash
(
  export GIT_INDEX_FILE="$shots.index"
  heads=$(git ls-remote --heads origin refs/heads/assets) || exit 1
  if [ -n "$heads" ]; then
    git fetch origin assets || exit 1
    base=$(git rev-parse --verify origin/assets) || exit 1
    git read-tree "$base" || exit 1
    parent=(-p "$base")
  else
    git read-tree --empty || exit 1
    parent=()
  fi
  for file in "$shots"/*.png; do
    blob=$(git hash-object -w "$file") || exit 1
    git update-index --add --cacheinfo "100644,$blob,<n>/${file##*/}" || exit 1
  done
  tree=$(git write-tree) || exit 1
  commit=$(git commit-tree "$tree" "${parent[@]}" -m "chore(assets): visual check for #<n> at <short sha>") || exit 1
  rm "$GIT_INDEX_FILE" || exit 1
  git push origin "${commit:?}:refs/heads/assets"
)
```

- Run the block whole, in one call. The first failed step ends it with a non-zero exit before the push: each step carries its own `|| exit 1`, because `set -e` does nothing in the Bash tool.
- The commit has no parent only when `git ls-remote` succeeds and prints nothing: the branch does not exist yet.
- A rejected push means another peer appended first: run the block again.
- `git ls-tree --name-only origin/assets <n>/` lists every file you link, before you link it.

## The PR

- Push the branch, then `gh pr create` with `Closes #<n>`. Your ticket branch, a `--force-with-lease` on it after a rebase and your append to `assets` are yours to push without asking. `trunk` is never yours. Do not merge and do not watch CI.
- Evidence a criterion turns on goes in the PR body in full: for a measurement such as a uiautomator `bounds`, the lines themselves. State only what a run showed.
- A deleted test is listed with the rule it covered and the test that still covers it, or why the rule is gone.

## The reply

- Before the PR URL, the orchestrator hears nothing but a named blocker. Then 1-2 lines: the PR URL and the exit code of the module runs.
- After that, one message per orchestrator message. A fix report quotes, for each blocking item, the command and the output line that shows the fix. A claim without output is not a report.
- After the merge, shut down any emulator you booted, leave the worktree clean and say so. The orchestrator closes the cycle.
