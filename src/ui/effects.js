/**
 * WD // reusable visual components
 *
 * These helpers only touch presentation. They never read or write app state,
 * filters, routes or data.
 */

const GLYPHS = "01#/\\<>=+*ABCDEF#$%&";
const BOOT_SESSION_KEY = "wd.boot-shown";

const prefersReducedMotion = () =>
  typeof window.matchMedia === "function" &&
  window.matchMedia("(prefers-reduced-motion: reduce)").matches;

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

/* ------------------------------------------------------------------ *
 * ScrambleText
 * Resolves characters left to right.
 * ------------------------------------------------------------------ */
export class ScrambleText {
  /**
   * @param {HTMLElement} element
   * @param {{duration?: number, glyphs?: string}} [options]
   */
  constructor(element, options = {}) {
    this.element = element;
    this.duration = options.duration ?? 620;
    this.glyphs = options.glyphs ?? GLYPHS;
    this.target = element ? element.textContent ?? "" : "";
  }

  run() {
    const el = this.element;
    if (!el || !this.target) return this;
    if (prefersReducedMotion()) return this;

    const total = this.target.length;
    const start = performance.now();
    let frame = 0;

    const step = (now) => {
      const progress = Math.min((now - start) / this.duration, 1);
      const revealed = Math.floor(progress * total);
      let output = "";

      for (let i = 0; i < total; i += 1) {
        const char = this.target[i];
        if (char === " " || i < revealed) {
          output += char;
        } else {
          output += this.glyphs[(Math.random() * this.glyphs.length) | 0];
        }
      }

      el.textContent = output;

      if (progress < 1) {
        frame = requestAnimationFrame(step);
      } else {
        el.textContent = this.target;
        el.dataset.decoded = "true";
      }
      this.frame = frame;
    };

    this.frame = requestAnimationFrame(step);
    return this;
  }

  static run(element, options) {
    return new ScrambleText(element, options).run();
  }
}

/* ------------------------------------------------------------------ *
 * GlitchText
 * Short grayscale slice jitter. One class toggle, CSS does the work.
 * ------------------------------------------------------------------ */
export class GlitchText {
  static flicker(element, ms = 260) {
    if (!element || prefersReducedMotion()) return;
    element.classList.remove("is-glitching");
    void element.offsetWidth;
    element.classList.add("is-glitching");
    window.clearTimeout(element._glitchTimer);
    element._glitchTimer = window.setTimeout(() => {
      element.classList.remove("is-glitching");
    }, ms);
  }

  static bindHover(root = document) {
    root.addEventListener(
      "pointerover",
      (event) => {
        const target = event.target.closest?.("[data-glitch]");
        if (!target || target.contains(event.relatedTarget)) return;
        GlitchText.flicker(target);
      },
      { passive: true },
    );
  }
}

/* ------------------------------------------------------------------ *
 * ScanlineOverlay
 * Fixed 1px scanlines. Pure CSS paint, no animation loop.
 * ------------------------------------------------------------------ */
export class ScanlineOverlay {
  static mount(container = document.body) {
    if (!container || container.querySelector(".scanlines")) return null;
    const layer = document.createElement("div");
    layer.className = "scanlines";
    layer.setAttribute("aria-hidden", "true");
    container.prepend(layer);
    return layer;
  }
}

/* ------------------------------------------------------------------ *
 * HudPanel
 * Adds the bordered panel class and an optional header strip.
 * ------------------------------------------------------------------ */
export class HudPanel {
  constructor(element, options = {}) {
    this.element = element;
    if (!element) return;
    element.classList.add("hud-panel");

    if (options.label) {
      const strip = document.createElement("div");
      strip.className = "hud-panel__strip";
      strip.setAttribute("aria-hidden", "true");
      strip.textContent = options.label;
      element.prepend(strip);
    }
  }

  static mountAll(root = document) {
    root.querySelectorAll("[data-hud-label]").forEach((element) => {
      if (element.querySelector(":scope > .hud-panel__strip")) return;
      new HudPanel(element, { label: element.dataset.hudLabel });
    });
  }
}

/* ------------------------------------------------------------------ *
 * BootSequence
 * Logo glitch reveal, typed boot line, fade out.
 * ------------------------------------------------------------------ */
export class BootSequence {
  /**
   * @param {HTMLElement} root
   * @param {{onFinish?: () => void, sessionKey?: string}} [options]
   */
  constructor(root, options = {}) {
    this.root = root;
    this.onFinish = options.onFinish;
    this.sessionKey = options.sessionKey ?? BOOT_SESSION_KEY;
    this.textNode = root?.querySelector("[data-boot-text]");
    this.skip = root?.querySelector("[data-boot-skip]");
    this.line = "ctOS BOOTING...";
    this.done = false;

    this.finish = this.finish.bind(this);
  }

  start() {
    if (!this.root) return this;

    if (prefersReducedMotion() || this.seen()) {
      this.finish();
      return this;
    }

    this.root.hidden = false;
    this.root.classList.add("boot--active");
    this.bindSkip();
    this.play();
    return this;
  }

  seen() {
    try {
      return window.sessionStorage.getItem(this.sessionKey) === "true";
    } catch {
      return false;
    }
  }

  remember() {
    try {
      window.sessionStorage.setItem(this.sessionKey, "true");
    } catch {
      /* storage can be blocked; the splash still closes */
    }
  }

  bindSkip() {
    if (this.skip) this.skip.addEventListener("click", this.finish);
    document.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && !this.done) this.finish();
    });
  }

  async play() {
    await wait(120);
    this.root.classList.add("boot--glitch");

    const text = this.textNode;
    if (text) {
      text.textContent = "";
      for (let i = 0; i < this.line.length; i += 1) {
        if (this.done) return;
        text.textContent = this.line.slice(0, i + 1);
        await wait(34);
      }
    }

    await wait(320);
    this.finish();
  }

  finish() {
    if (!this.root || this.done) return;
    this.done = true;
    this.remember();
    this.root.classList.add("boot--done");
    this.root.classList.remove("boot--active");
    document.documentElement.classList.add("is-ready");
    window.setTimeout(() => {
      this.root.hidden = true;
    }, 520);
    if (typeof this.onFinish === "function") this.onFinish();
  }
}

/* ------------------------------------------------------------------ *
 * Ambient helpers
 * ------------------------------------------------------------------ */
export function startClock(selector = "[data-clock]") {
  const nodes = document.querySelectorAll(selector);
  if (!nodes.length) return () => {};

  const render = () => {
    const now = new Date();
    const stamp = now.toLocaleTimeString("en-GB", { hour12: false });
    nodes.forEach((node) => {
      node.textContent = stamp;
    });
  };

  render();
  const timer = window.setInterval(render, 1000);
  return () => window.clearInterval(timer);
}

export function setupPointerGlow(root = document.documentElement) {
  if (prefersReducedMotion()) return;
  if (!window.matchMedia("(pointer: fine)").matches) return;

  let queued = false;
  let x = 0;
  let y = 0;

  const apply = () => {
    queued = false;
    root.style.setProperty("--wd-pointer-x", `${x}px`);
    root.style.setProperty("--wd-pointer-y", `${y}px`);
  };

  window.addEventListener(
    "pointermove",
    (event) => {
      x = event.clientX;
      y = event.clientY;
      if (!queued) {
        queued = true;
        requestAnimationFrame(apply);
      }
    },
    { passive: true },
  );
}
