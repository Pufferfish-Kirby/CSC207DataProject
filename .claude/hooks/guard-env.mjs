// PreToolUse hook: Claude may check that .env files EXIST, but never read them.
// Exit code 2 = block the tool call and show stderr to Claude.
let raw = "";
process.stdin.on("data", (d) => (raw += d)).on("end", () => {
  let evt;
  try {
    evt = JSON.parse(raw);
  } catch {
    process.exit(0);
  }
  const tool = evt.tool_name || "";
  const input = evt.tool_input || {};

  const deny = (why) => {
    process.stderr.write(
      `Blocked by guard-env hook: ${why}. Claude may only check that .env exists (e.g. "ls -a" or "test -f .env"), never read it.\n`
    );
    process.exit(2);
  };

  // A path whose final component is .env / .env.local / .env.prod ... (templates are fine).
  const isEnvPath = (p) => {
    if (typeof p !== "string") return false;
    const base = p.split(/[\\/]/).pop().toLowerCase();
    return /^\.env(\..+)?$/.test(base) && !/^\.env\.(example|sample|template)$/.test(base);
  };
  // .env mentioned anywhere inside a command / arbitrary text.
  const mentionsEnv =
    /(^|[\\/\s"'=:(])\.env(?!\.(?:example|sample|template)(?![\w-]))(?:\.[\w-]+)*(?![\w-])/i;
  const wildcardEnv = /\.e[*?\[]/; // e.g. "cat .e*"

  if (["Read", "Edit", "Write", "NotebookEdit"].includes(tool)) {
    if (isEnvPath(input.file_path) || isEnvPath(input.notebook_path)) deny(`${tool} on a .env file`);
  } else if (tool === "Grep") {
    if (isEnvPath(input.path) || mentionsEnv.test(String(input.glob || ""))) deny("Grep targeting a .env file");
  } else if (tool === "Bash" || tool === "PowerShell") {
    const cmd = String(input.command || "");
    if (wildcardEnv.test(cmd)) deny("wildcard that could match .env");
    if (mentionsEnv.test(cmd)) {
      // Allowlist, not denylist: a segment that mentions .env must be EXACTLY an existence command
      // followed only by simple flags and plain path tokens. No parentheses, quotes, $, @, braces or
      // method calls, so "(Get-Item .env).OpenText()" and similar tricks are rejected.
      const existence =
        /^\s*(test\s+-[efd]|\[\s+-[efd]|ls|dir|stat|Test-Path|Get-Item|Get-ChildItem|gci)(\s+(-{1,2}[A-Za-z]+|[\w./\\:-]+))*\s*\]?\s*$/i;
      // Split on every shell command separator: && || ; & and newlines.
      const segments = cmd.split(/&&|\|\||;|&|\r?\n|\r/);
      for (const seg of segments) {
        if (!mentionsEnv.test(seg)) continue;
        if (/[|<>`]|\$\(/.test(seg)) deny("pipe/redirect/substitution in a command touching .env");
        if (!existence.test(seg)) deny("command that may read .env");
      }
    }
  } else if (tool !== "Glob") {
    // MCP tools (ctx_execute, ctx_index, ...) can read files too; Glob only lists names, so it is allowed.
    if (mentionsEnv.test(JSON.stringify(input))) deny(`${tool} referencing a .env file`);
  }
  process.exit(0);
});
