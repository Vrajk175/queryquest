// Solve page: editor, Run, Submit, hints, table tabs.
// Talks to SubmissionApiController (/api/questions/{slug}/...).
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
    } catch (e) {
      result.replaceChildren();
      showError(output, e.message);
    } finally {
      busy(false);
    }
  }

  function correctPanel(data) {
    const box = el("div", "result ok");
    box.appendChild(el("h2", null, "Correct"));
    box.appendChild(el("p", null, data.message));
    const toggle = el("button", "btn btn-ghost", "See solution and explanation");
    toggle.type = "button";
    toggle.style.marginTop = "12px";
    const solution = el("div", "solution");
    solution.hidden = true;
    solution.appendChild(el("pre", null, data.solution));
    solution.appendChild(el("p", null, data.explanation));
    toggle.addEventListener("click", () => { solution.hidden = !solution.hidden; });
    box.append(toggle, solution);
    return box;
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
    return box;
  }

  // ---------- Hints (module 1: free; the hint wallet arrives in a later module) ----------
  let hintsShown = 0;
  async function showHint() {
    if (hintsShown >= hintCount) return;
    try {
      const response = await fetch(api + "/hints/" + (hintsShown + 1));
      if (!response.ok) throw new Error();
      const hint = await response.json();
      hintsShown++;
      const box = el("div", "hint");
      box.appendChild(el("b", null, "Hint " + hint.layer + ". "));
      // Layer 3 is a query skeleton: show it as code
      box.appendChild(hint.layer === 3 ? el("pre", null, hint.body) : document.createTextNode(hint.body));
      hintsBox.appendChild(box);
      if (hintsShown >= hintCount) {
        hintBtn.disabled = true;
        hintBtn.textContent = "No more hints";
      } else {
        hintBtn.textContent = "💡 Show hint " + (hintsShown + 1) + " of " + hintCount;
      }
    } catch (e) {
      showError(output, "Couldn't load the hint. Please try again.");
    }
  }

  runBtn.addEventListener("click", run);
  submitBtn.addEventListener("click", submit);
  if (hintBtn) {
    hintBtn.textContent = "💡 Show hint 1 of " + hintCount;
    hintBtn.addEventListener("click", showHint);
  }
})();
