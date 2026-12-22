#!/usr/bin/env node
// Generates every store and icon bitmap from the HTML and SVG masters.
//
//   node tools/store/generate.mjs                # everything
//   node tools/store/generate.mjs icons graphic  # only some steps: icons, graphic, screenshots, overview
//
// Screenshots need the raw captures made by capture.sh. Requires Google Chrome (override with CHROME=) and ImageMagick.
import { execFileSync } from "node:child_process";
import { copyFileSync, existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { basename, dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../..");
const build = join(here, "build");
const listing = join(root, "fastlane/metadata/store");
const chrome = process.env.CHROME ?? "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";
const captions = JSON.parse(readFileSync(join(here, "captions.json"), "utf8"));
// Play falls back to the default language for graphics, and the icon and feature graphic hold no translatable text.
const defaultImages = join(listing, "en-US/images");

const STEPS = { icons, graphic, screenshots, overview };
const wanted = process.argv.slice(2);
for (const step of wanted) if (!STEPS[step]) throw new Error(`unknown step "${step}", expected: ${Object.keys(STEPS).join(", ")}`);

mkdirSync(build, { recursive: true });
const profile = mkdtempSync(join(tmpdir(), "h2go-store-"));
try {
  for (const [name, run] of Object.entries(STEPS)) if (wanted.length === 0 || wanted.includes(name)) run();
} finally {
  rmSync(profile, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 });
}

/** Screenshots a local HTML or SVG file at an exact pixel size, keeping transparency. */
function shoot(source, width, height) {
  const png = join(build, "shot.png");
  rmSync(png, { force: true });
  execFileSync(
    chrome,
    [
      "--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", `--user-data-dir=${profile}`,
      "--default-background-color=00000000", "--virtual-time-budget=3000",
      `--window-size=${width},${height}`, `--screenshot=${png}`, `file://${source}`,
    ],
    { stdio: "ignore", timeout: 60_000 },
  );
  if (!existsSync(png)) throw new Error(`Chrome rendered nothing for ${source}`);
  return png;
}

/** Writes a PNG without timestamps, so an unchanged master gives an unchanged file. */
function save(png, target, { size, opaque = false } = {}) {
  mkdirSync(dirname(target), { recursive: true });
  execFileSync("magick", [
    png, ...(size ? ["-resize", `${size}x${size}`] : []), ...(opaque ? ["-alpha", "off"] : []),
    "-strip", "-define", "png:exclude-chunks=date,time", `${opaque ? "PNG24" : "PNG32"}:${target}`,
  ]);
  report(target);
}

function report(target) {
  console.log(target.slice(root.length + 1));
}

function icons() {
  const master = readFileSync(join(root, "design/icon/icon.svg"), "utf8");
  const crop = (svg, viewBox, size) =>
    svg.replace(/width="108" height="108" viewBox="[^"]*"/, `width="${size}" height="${size}" viewBox="${viewBox}"`);
  const render = (name, svg) => {
    const file = join(build, `${name}.svg`);
    writeFileSync(file, svg);
    return shoot(file, 1024, 1024);
  };

  // Full squares: Google Play, iOS and launchers cut the corners themselves.
  const square = render("icon-square", crop(master, "18 18 72 72", 1024));
  save(square, join(defaultImages, "icon.png"), { size: 512, opaque: true });
  save(square, join(root, "h2go-app/src/main/ic_launcher-playstore.png"), { size: 512, opaque: true });
  save(square, join(root, "website/apple-touch-icon.png"), { size: 180, opaque: true });
  // A maskable icon keeps 10 % of spare room on each side.
  save(render("icon-maskable", crop(master, "9 9 90 90", 1024)), join(root, "website/icon-maskable.png"), { size: 512, opaque: true });

  const tile = (size) =>
    crop(master, "18 18 72 72", size)
      .replace("</defs>", '<clipPath id="tile"><rect x="18" y="18" width="72" height="72" rx="16"/></clipPath></defs><g clip-path="url(#tile)">')
      .replace("</svg>", "</g></svg>");
  const dark = { "#0D47A1": "#1E88E5", "#0A2A4F": "#0D47A1", "#0288D1": "#0277BD" };
  const darkTile = tile(40)
    .replace(/#0D47A1|#0A2A4F|#0288D1/g, (color) => dark[color])
    .replace(/#40C4FF(?="[^>]*\/><\/g><\/svg>)/, "#E1F6FF");
  for (const [path, svg] of [[".idea/icon.svg", tile(40)], ["website/favicon.svg", tile(40)], [".idea/icon_dark.svg", darkTile]]) {
    writeFileSync(join(root, path), svg);
    report(join(root, path));
  }
  save(render("icon-tile", tile(1024)), join(root, "website/icon.png"), { size: 512 });
}

function graphic() {
  save(shoot(join(root, "design/icon/feature-graphic.html"), 1024, 500), join(defaultImages, "featureGraphic.png"), { opaque: true });
}

/** Each screen has a template for what is under its caption, placed in the page they all share. */
function screenshots() {
  const page = readFileSync(join(here, "templates/page.html"), "utf8");
  for (const [locale, texts] of Object.entries(captions)) {
    const raw = join(build, "raw", locale);
    const strings = appStrings(locale);
    const shots = Object.entries(texts).map(([screen, caption], index) => {
      const content = readFileSync(join(here, `templates/${screen}.html`), "utf8");
      const values = { LANG: locale.slice(0, 2), ROOT: root, INDEX: index, CAPTION: escape(caption), RAW: raw };
      const html = page
        .replace("__CONTENT__", () => content)
        .replace(/__([A-Z]+)__/g, (_, key) => String(values[key]))
        .replace(/@string\/(\w+)/g, (_, name) => {
          if (!strings[name]) throw new Error(`no string "${name}" in the app for ${locale}`);
          return strings[name];
        });
      return { screen, html };
    });
    const missing = shots
      .flatMap(({ html }) => [...html.matchAll(/<img[^>]* src="([^"]+)"/g)].map(([, image]) => image))
      .filter((image) => !existsSync(image))
      .map((image) => basename(image, ".png"));
    if (missing.length > 0) {
      console.warn(`skipped ${locale} screenshots, no capture of: ${missing.join(", ")} (run tools/store/capture.sh)`);
      continue;
    }
    const target = join(listing, locale, "images/phoneScreenshots");
    mkdirSync(target, { recursive: true });
    for (const old of readdirSync(target)) if (old.endsWith(".png")) rmSync(join(target, old));
    shots.forEach(({ screen, html }, index) => {
      const page = join(build, `phone-${locale}-${screen}.html`);
      writeFileSync(page, html);
      save(shoot(page, 1080, 1920), join(target, `${index + 1}_${screen}.png`), { opaque: true });
    });
  }
}

/** The texts of the app module, as HTML: a screenshot that quotes the app then follows its changes. */
function appStrings(locale) {
  const values = locale === "en-US" ? "values" : `values-${locale.slice(0, 2)}`;
  const xml = readFileSync(join(root, `h2go-app/src/main/res/${values}/strings.xml`), "utf8");
  const unescape = (text) => text.replace(/\\u([0-9A-Fa-f]{4})/g, (_, code) => String.fromCharCode(parseInt(code, 16)));
  return Object.fromEntries([...xml.matchAll(/<string name="(\w+)">([^<]*)<\/string>/g)].map(([, name, text]) => [name, unescape(text)]));
}

/** One page showing the listing of every language as it would be uploaded, to review before publishing. */
function overview() {
  const LIMITS = { title: 30, short_description: 80, full_description: 4000 };
  const section = (locale) => {
    const read = (name) => readFileSync(join(listing, locale, `${name}.txt`), "utf8").trim();
    const shotsDir = join(listing, locale, "images/phoneScreenshots");
    const shots = existsSync(shotsDir) ? readdirSync(shotsDir).filter((name) => name.endsWith(".png")).sort() : [];
    const counts = Object.entries(LIMITS).map(([name, max]) => {
      const count = [...read(name)].length;
      return `<li${count > max ? ' class="over"' : ""}>${name}: ${count} of ${max}</li>`;
    });
    return `<section lang="${locale.slice(0, 2)}"><h2>${locale}</h2><img class="feature" src="file://${defaultImages}/featureGraphic.png" alt="">
<div class="head"><img src="file://${defaultImages}/icon.png" alt=""><div><h1>${escape(read("title"))}</h1><p>${escape(read("short_description"))}</p></div></div>
<div class="shots">${shots.map((name) => `<img src="file://${shotsDir}/${name}" alt="">`).join("") || "No screenshots"}</div>
<p class="full">${escape(read("full_description"))}</p><h3>Release note</h3><p class="full">${escape(read("changelogs/default"))}</p><ul>${counts.join("")}</ul></section>`;
  };
  const page = join(build, "overview.html");
  writeFileSync(page, `<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>H₂Go! store listing</title>
<style>body{margin:0;padding:32px;display:flex;flex-wrap:wrap;gap:48px;font:15px/1.5 system-ui,sans-serif;color:#0A2A4F;background:#F8FCFF}
section{flex:1 1 400px;max-width:560px;min-width:0}h2{margin:0 0 12px}.feature{width:100%;border-radius:12px}.head{display:flex;gap:16px;align-items:center;margin:20px 0}
.head img{width:80px;border-radius:18px}h1{margin:0;font-size:24px}.head p{margin:4px 0 0}.shots{display:flex;gap:12px;overflow-x:auto}.shots img{height:400px;border-radius:12px}
.full{white-space:pre-line}ul{padding-left:18px}.over{color:#B3261E;font-weight:700}</style>
${Object.keys(captions).map(section).join("\n")}</html>\n`);
  report(page);
}

function escape(text) {
  return text.replace(/&/g, "&amp;").replace(/</g, "&lt;");
}
