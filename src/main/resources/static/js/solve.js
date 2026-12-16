// Solve page: editor, Run, Submit, hints, table tabs.
// Talks to SubmissionApiController and HintApiController (/api/questions/{slug}/...).
(function () {
  "use strict";

  const page = document.getElementById("solve-page");
  const slug = page.dataset.slug;
  const hintCount = Number(page.dataset.hintCount || 0);
  const api = "/api/questions/" + encodeURIComponent(slug);

  const output = document.getElementById("output");
  const result = document.getElementById("result");
  const runBtn = document.getElementById("run-btn");
  const submitBtn = document.getElementById("submit-btn");
  const hintBtn = document.getElementById("hint-btn");
  const hintsBox = document.getElementById("hints");

  // ---------- editor ----------
  const textarea = document.getElementById("editor");
  let editor = null;
  if (window.CodeMirror) {
    editor = CodeMirror.fromTextArea(textarea, {
      mode: "text/x-pgsql", lineNumbers: true, indentUnit: 2, tabSize: 2,
      extraKeys: { "Ctrl-Enter": run, "Cmd-Enter": run }
    });
  } else {
    // Fallback if the CDN can't be reached: plain textarea still works
    textarea.addEventListener("keydown", e => {
      if ((e.ctrlKey || e.metaKey) && e.key === "Enter") { e.preventDefault(); run(); }
    });
  }
  const getSql = () => (editor ? editor.getValue() : textarea.value);

  // ---------- table tabs ----------
  document.querySelectorAll(".tab").forEach(tab => {
    tab.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach(t => {
        t.classList.toggle("active", t === tab);
        t.setAttribute("aria-selected", t === tab);
      });
      document.querySelectorAll(".table-preview").forEach(p => {
        p.hidden = p.dataset.table !== tab.dataset.tab;
      });
    });
  });

  // ---------- helpers ----------
  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;   // textContent: never inject HTML
    return node;
  }

  function tableOf(view) {
    if (!view || view.rowCount === 0) return el("p", "muted small", "The query ran but returned 0 rows.");
    const table = el("table", "data");
    const headRow = el("tr");
    view.columns.forEach(c => headRow.appendChild(el("th", null, c)));
    table.appendChild(el("thead")).appendChild(headRow);
    const body = el("tbody");
    view.rows.forEach(r => {
      const tr = el("tr");
      r.forEach(v => tr.appendChild(v === null ? el("td", "null", "NULL") : el("td", null, v)));
      body.appendChild(tr);
    });
    table.appendChild(body);
    const wrap = el("div", "scroll");
    wrap.appendChild(table);
    return wrap;
  }

  function showError(container, message) {
    container.replaceChildren(el("div", "error", message));
  }

  async function post(path) {
    const response = await fetch(api + path, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ sql: getSql() })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.error || "Something went wrong. Please try again.");
    return data;
  }

  function busy(on) {
    runBtn.disabled = on;
    submitBtn.disabled = on;
  }

  function renderOutput(view) {
    const label = el("div", "output-label",
      "Output · " + view.rowCount + " row" + (view.rowCount === 1 ? "" : "s") + " · " + view.millis + " ms" +
      (view.truncated ? " · only the first " + view.rowCount + " rows are shown" : ""));
    const panel = el("div", "panel");
    panel.appendChild(tableOf(view));
    output.replaceChildren(label, panel);
  }

  // ---------- Run ----------
  async function run() {
    busy(true);
    result.replaceChildren();
    try {
      renderOutput(await post("/run"));
    } catch (e) {
      showError(output, e.message);
    } finally {
      busy(false);
    }
  }

  // ---------- Submit ----------
  async function submit() {
    busy(true);
    try {
      const data = await post("/submit");
      renderOutput(data.yours);
      result.replaceChildren(data.correct ? correctPanel(data) : wrongPanel(data));
      if (data.wallet && wallet) wallet = data.wallet;   // a clean solve may have earned a hint back
      updateTopBar(data.wallet, data.totalXp);
      renderHintButton();
      if (data.hintMessage && data.hintMessage.indexOf("+1 hint") !== -1) toast("💡 +1 hint earned");
    } catch (e) {
      result.replaceChildren();
      showError(output, e.message);
    } finally {
      busy(false);
    }
  }

  function correctPanel(data) {
    const box = el("div", "result ok");
    const title = el("h2", null, "Correct ");
    // +XP pop only on the first correct solve of this question (spec 5.7)
    if (data.xpGained > 0) title.appendChild(el("span", "xp-pop", "+" + data.xpGained + " XP"));
    box.appendChild(title);
    box.appendChild(el("p", null, data.message));
    if (data.hintMessage) box.appendChild(el("p", "hint-msg", data.hintMessage));

    const row = el("div", "row");
    const next = el("a", "btn btn-primary", "Next question");
    next.href = nextUrl();
    const toggle = el("button", "btn btn-ghost", "See solution and explanation");
    toggle.type = "button";
    toggle.setAttribute("aria-expanded", "false");
    row.append(next, toggle);
    box.appendChild(row);

    const solution = el("div", "solution");
    solution.hidden = true;
    solution.appendChild(el("pre", null, data.solution));
    solution.appendChild(el("p", null, data.explanation));
    toggle.addEventListener("click", () => {
      solution.hidden = !solution.hidden;
      toggle.setAttribute("aria-expanded", String(!solution.hidden));
    });
    box.appendChild(solution);
    return box;
  }

  function nextUrl() {
    const params = new URLSearchParams({ after: slug });
    if (page.dataset.filterLevel) params.set("level", page.dataset.filterLevel);
    if (page.dataset.filterTopic) params.set("topic", page.dataset.filterTopic);
    return "/practice/next?" + params.toString();
  }

  function wrongPanel(data) {
    const box = el("div", "result bad");
    box.appendChild(el("h2", null, "Not quite"));
    box.appendChild(el("p", null, data.message + " Compare the two outputs below."));
    const compare = el("div", "compare");
    [["Your output", data.yours], ["Expected output", data.expected]].forEach(([title, view]) => {
      const panel = el("div", "panel");
      panel.appendChild(el("div", "output-label", title));
      panel.appendChild(tableOf(view));
      compare.appendChild(panel);
    });
    box.appendChild(compare);

    const row = el("div", "row");
    const again = el("button", "btn btn-ghost", "Try again");
    again.type = "button";
    again.addEventListener("click", () => (editor ? editor.focus() : textarea.focus()));
    row.appendChild(again);
    if (hintBtn) {
      const hint = el("button", "btn btn-hint", "💡 Use a hint");
      hint.type = "button";
      hint.disabled = hintBtn.disabled;
      hint.addEventListener("click", showHint);
      row.appendChild(hint);
    }
    box.appendChild(row);
    return box;
  }

  // ---------- Top bar + toast ----------
  function toast(message) {
    const t = document.getElementById("toast");
    t.textContent = message;
    t.classList.add("show");
    clearTimeout(t._timer);
    t._timer = setTimeout(() => t.classList.remove("show"), 3200);
  }

  function updateTopBar(wallet, totalXp) {
    if (typeof totalXp === "number") document.getElementById("top-xp").textContent = totalXp;
    const box = document.getElementById("top-hints");
    if (!wallet || !box || box.dataset.level !== wallet.level) return;
    const tip = wallet.levelLabel + ": " + wallet.hintsLeft + " of " + wallet.max + " hints left";
    box.title = tip;
    box.setAttribute("aria-label", tip);
    box.querySelectorAll(".bulb").forEach((b, i) => b.classList.toggle("empty", i >= wallet.hintsLeft));
  }

  // ---------- Hints: one wallet per level, enforced by the server (spec 6.1) ----------
  let hintsOpened = Number(page.dataset.hintsOpened || 0);
  let wallet = hintBtn ? {
    hintsLeft: Number(hintBtn.dataset.left),
    levelLabel: hintBtn.dataset.levelLabel,
    streakTarget: Number(hintBtn.dataset.streakTarget)
  } : null;

  function noHintsText(w) {
    return "No hints left in " + w.levelLabel + ". Solve " + w.streakTarget +
      " in a row without hints to earn one.";
  }

  function renderHintButton() {
    if (!hintBtn) return;
    if (hintsOpened >= hintCount) {
      hintBtn.disabled = true;
      hintBtn.textContent = "All hints shown";
    } else if (wallet.hintsLeft <= 0) {
      hintBtn.disabled = true;
      hintBtn.textContent = "💡 " + noHintsText(wallet);
    } else {
      hintBtn.disabled = false;
      hintBtn.textContent = "💡 Use a hint (" + wallet.hintsLeft + " left in " + wallet.levelLabel + ")";
    }
  }

  function addHintBox(step, body) {
    const box = el("div", "hint");
    box.appendChild(el("b", null, "Hint " + step + ". "));
    // Step 3 is a query skeleton: show it as code
    box.appendChild(step === 3 ? el("pre", null, body) : el("span", null, body));
    hintsBox.appendChild(box);
  }

  let hintBusy = false;
  async function showHint() {
    if (hintBusy || !hintBtn || hintBtn.disabled) return;
    hintBusy = true;
    hintBtn.disabled = true;
    try {
      const response = await fetch(api + "/hints/next", { method: "POST" });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        // 403: wallet empty (maybe spent in another tab); the server's message says how to earn one back
        toast(data.error || "Couldn't open the hint. Please try again.");
        if (response.status === 403) wallet.hintsLeft = 0;
        if (response.status === 400) hintsOpened = hintCount;
        return;
      }
      hintsOpened = data.step;
      wallet = data.wallet;
      addHintBox(data.step, data.body);
      updateTopBar(data.wallet);
      // The red panel has its own hint button: keep it in step with the main one
      result.querySelectorAll(".btn-hint").forEach(b => { b.disabled = hintsOpened >= hintCount || wallet.hintsLeft <= 0; });
    } catch (e) {
      toast("Couldn't open the hint. Please try again.");
    } finally {
      hintBusy = false;
      renderHintButton();
    }
  }

  runBtn.addEventListener("click", run);
  submitBtn.addEventListener("click", submit);
  if (hintBtn) {
    renderHintButton();
    hintBtn.addEventListener("click", showHint);
  }
})();
