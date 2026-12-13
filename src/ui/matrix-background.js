/**
 * MatrixBackground
 *
 * Canvas rain of 0/1, katakana and hex glyphs in neutral grey to white.
 * Runs on requestAnimationFrame with a fixed frame budget, pauses when the
 * tab is hidden, and draws one static frame when reduced motion is requested.
 */

const CHARSET = "01アイウエオカキクケコサシスセソタチツテトナニヌネノ0123456789ABCDEF";
const FONT_STACK = '"Share Tech Mono", "JetBrains Mono", monospace';
const FRAME_MS = 55; // ~18 fps, enough for rain and cheap on the GPU
const MAX_DPR = 1.5;

export class MatrixBackground {
  /**
   * @param {HTMLCanvasElement} canvas
   * @param {{fontSize?: number, speed?: number}} [options]
   */
  constructor(canvas, options = {}) {
    this.canvas = canvas;
    this.ctx = canvas ? canvas.getContext("2d") : null;
    this.fontSize = options.fontSize ?? 16;
    this.speed = options.speed ?? 0.55;
    this.drops = [];
    this.columns = 0;
    this.rows = 0;
    this.frame = 0;
    this.last = 0;
    this.running = false;
    this.reduced =
      typeof window.matchMedia === "function" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    this.tick = this.tick.bind(this);
    this.handleResize = this.handleResize.bind(this);
    this.handleVisibility = this.handleVisibility.bind(this);
  }

  start() {
    if (!this.ctx || this.running) return this;
    this.resize();
    window.addEventListener("resize", this.handleResize, { passive: true });
    document.addEventListener("visibilitychange", this.handleVisibility);

    if (this.reduced) {
      this.drawStatic();
      return this;
    }

    this.running = true;
    this.frame = requestAnimationFrame(this.tick);
    return this;
  }

  stop() {
    this.running = false;
    cancelAnimationFrame(this.frame);
    return this;
  }

  handleVisibility() {
    if (document.hidden) {
      this.stop();
    } else if (!this.reduced) {
      this.start();
    }
  }

  handleResize() {
    this.resize();
    if (this.reduced) this.drawStatic();
  }

  resize() {
    if (!this.canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, MAX_DPR);
    this.width = window.innerWidth;
    this.height = window.innerHeight;
    this.canvas.width = Math.floor(this.width * dpr);
    this.canvas.height = Math.floor(this.height * dpr);
    this.ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    this.ctx.font = `${this.fontSize}px ${FONT_STACK}`;
    this.ctx.textBaseline = "top";

    this.columns = Math.ceil(this.width / this.fontSize);
    this.rows = Math.ceil(this.height / this.fontSize);
    this.drops = Array.from(
      { length: this.columns },
      () => Math.random() * this.rows,
    );
  }

  tick(now) {
    if (!this.running) return;
    this.frame = requestAnimationFrame(this.tick);
    if (now - this.last < FRAME_MS) return;
    this.last = now;

    const ctx = this.ctx;
    ctx.fillStyle = "rgba(0, 0, 0, 0.09)";
    ctx.fillRect(0, 0, this.width, this.height);
    ctx.font = `${this.fontSize}px ${FONT_STACK}`;

    for (let i = 0; i < this.columns; i += 1) {
      const char = CHARSET[(Math.random() * CHARSET.length) | 0];
      const x = i * this.fontSize;
      const y = this.drops[i] * this.fontSize;
      const bright = Math.random() > 0.94;

      ctx.fillStyle = bright ? "rgba(255, 255, 255, 0.85)" : "rgba(138, 138, 138, 0.55)";
      ctx.fillText(char, x, y);

      this.drops[i] += this.speed;
      if (y > this.height && Math.random() > 0.975) {
        this.drops[i] = 0;
      }
    }
  }

  drawStatic() {
    const ctx = this.ctx;
    ctx.clearRect(0, 0, this.width, this.height);
    ctx.font = `${this.fontSize}px ${FONT_STACK}`;
    ctx.fillStyle = "rgba(138, 138, 138, 0.28)";
    for (let i = 0; i < this.columns; i += 2) {
      for (let row = 0; row < this.rows; row += 3) {
        const char = CHARSET[(Math.random() * CHARSET.length) | 0];
        ctx.fillText(char, i * this.fontSize, row * this.fontSize);
      }
    }
  }
}
