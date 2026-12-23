const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const source = fs.readFileSync(path.join(__dirname, "plugin.js"), "utf8");
const boards = vm.runInNewContext(source + "\nboards;");
const escape = value => String(value).replace(/[&<>"']/g, char => ({
  "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;",
})[char]);
const linkAttributes = shape => shape.url
  ? ` href="${escape(shape.url)}" target="_blank" rel="noopener noreferrer" aria-label="${escape(shape.name)}"`
  : "";

const renderLayer = shape => {
  const tag = shape.url ? "a" : "div";
  const position = `left:${shape.x}px;top:${shape.y}px;width:${shape.w}px`;
  if (shape.kind === "box") {
    const border = shape.border ? `;border:1px solid ${shape.border}` : "";
    return `<${tag}${linkAttributes(shape)} class="layer box" style="${position};height:${shape.h}px;background:${shape.fill};border-radius:${shape.r}px${border}"></${tag}>`;
  }
  const fallback = shape.family === "Crimson Pro" ? "Georgia,serif" : "system-ui,sans-serif";
  return `<${tag}${linkAttributes(shape)} class="layer copy" style="${position};font:${shape.weight} ${shape.size}px/${shape.line} '${shape.family}',${fallback};color:${shape.fill}">${escape(shape.value)}</${tag}>`;
};

const renderBoard = board => `<figure><figcaption>${escape(board.name)} <span>${board.w} × ${board.h}</span></figcaption><div class="board" style="width:${board.w}px;height:${board.h}px;background:${board.fill};border-radius:${board.name.startsWith("Daily quote")?20:0}px">${board.shapes.map(renderLayer).join("\n")}</div></figure>`;
const html = `<!doctype html>
<html lang="en">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Gitakosha design preview</title>
<style>
*{box-sizing:border-box} body{margin:0;padding:32px;background:#ede8de;color:#1f1d1a;font:16px/1.45 system-ui,sans-serif}
h1{margin:0 0 8px;font:600 36px Georgia,serif} header p{margin:0 0 28px;max-width:66ch}
section{display:flex;flex-wrap:wrap;align-items:flex-start;gap:32px;margin-bottom:32px}
figure{margin:0;max-width:100%;overflow-x:auto} figcaption{padding:0 0 8px;font-weight:600} figcaption span{font-weight:400;color:#5a544c;margin-left:8px}
.board{position:relative;overflow:hidden;isolation:isolate}.layer{position:absolute;display:block}.copy{white-space:pre-line;text-decoration:none}
a.layer:focus-visible{outline:2px solid #9a5b13;outline-offset:2px}
</style>
<header><h1>Gitakosha</h1><p>Support page and quote-of-the-day designs. Payment buttons await destination URLs. The reader and verse links use the proposed public domain.</p></header>
<section aria-label="Support page">${boards.slice(0,2).map(renderBoard).join("\n")}</section>
<section aria-label="Daily quote widgets">${boards.slice(2).map(renderBoard).join("\n")}</section>
</html>`;
fs.writeFileSync(path.join(__dirname,"preview.html"),html);
