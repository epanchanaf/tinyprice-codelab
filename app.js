(() => {
  "use strict";

  const pages = [...document.querySelectorAll(".lesson-page")];
  const links = [...document.querySelectorAll("[data-step-link]")];
  const stepLinks = [...document.querySelectorAll(".step-link")];
  const prevButton = document.querySelector("#prevButton");
  const nextButton = document.querySelector("#nextButton");
  const doneCheckbox = document.querySelector("#doneCheckbox");
  const progressValue = document.querySelector("#progressValue");
  const progressLabel = document.querySelector("#progressLabel");
  const progressPercent = document.querySelector("#progressPercent");
  const stepCounter = document.querySelector("#stepCounter");
  const themeButton = document.querySelector("#themeButton");
  const menuButton = document.querySelector("#menuButton");
  const lessonNav = document.querySelector("#lessonNav");
  const navScrim = document.querySelector("#navScrim");
  const toast = document.querySelector("#toast");
  const completeCodelab = document.querySelector("#completeCodelab");
  // Nueva versión para que el progreso previo no marque pasos distintos tras reordenarlos.
  const storageKey = "tinyprice-codelab-state-v5";
  let currentStep = 0;
  let toastTimer;

  const modeButtons = document.querySelectorAll("[data-mode]");
  const modeKey = "tinyprice-codelab-mode";
  const urlMode = location.protocol === "file:" ? null : new URLSearchParams(location.search).get("modo");
  const modes = new Map([
    ["local", "Docker local"],
    ["nube", "Supabase Cloud"],
    ["google", "Google Cloud Run"],
  ]);
  const selectedMode = urlMode ?? localStorage.getItem(modeKey);
  let mode = modes.has(selectedMode) ? selectedMode : "local";

  const saved = readState();
  const completed = new Set(saved.completed || []);
  const qa = new Set(saved.qa || []);

  function readState() {
    try {
      return JSON.parse(localStorage.getItem(storageKey + "-" + mode)) || {};
    } catch {
      return {};
    }
  }

  function writeState() {
    localStorage.setItem(modeKey, mode);
    localStorage.setItem(storageKey + "-" + mode, JSON.stringify({
      currentStep,
      completed: [...completed],
      qa: [...qa],
      theme: document.documentElement.dataset.theme || "light",
    }));
  }

  function displayMode() {
    modeButtons.forEach((button) => {
      button.setAttribute("aria-pressed", String(button.dataset.mode === mode));
    });
    document.querySelectorAll("[data-route]").forEach((block) => {
      block.hidden = block.dataset.route !== mode;
    });
    document.querySelectorAll("[data-qa]").forEach((box) => {
      box.checked = qa.has(box.dataset.qa);
    });
    completeCodelab.textContent = completed.size === pages.length ? "¡Completado! ✓" : "Completar codelab";
  }

  modeButtons.forEach((button) => button.addEventListener("click", () => {
    const nextMode = button.dataset.mode;
    if (nextMode === mode) return;
    writeState();
    mode = nextMode;
    const state = readState();
    // Los pasos de Android y TinyFish son comunes. Cada servidor tiene su propio progreso.
    const common = [...completed].filter((index) => index < 9);
    completed.clear();
    for (const index of [...common, ...(state.completed || [])]) completed.add(index);
    qa.clear();
    for (const key of state.qa || []) qa.add(key);
    displayMode();
    const url = new URL(location.href);
    url.searchParams.set("modo", mode);
    if (url.protocol !== "file:") history.replaceState(null, "", url);
    showStep(currentStep, { instant: true });
    showToast(modes.get(mode));
  }));

  const queries = document.getElementById("query-count");
  const candidates = document.getElementById("candidate-count");
  const estimate = document.getElementById("agent-count");
  function estimateCalls() {
    estimate.textContent = queries.checkValidity() && candidates.checkValidity()
      ? String(queries.valueAsNumber * candidates.valueAsNumber)
      : "Revisa las cantidades";
  }
  queries.addEventListener("input", estimateCalls);
  candidates.addEventListener("input", estimateCalls);
  estimateCalls();

  function stepFromHash() {
    const match = window.location.hash.match(/^#step-(\d+)$/);
    if (!match) return null;
    const value = Number(match[1]);
    return Number.isInteger(value) && value >= 0 && value < pages.length ? value : null;
  }

  function showStep(index, options = {}) {
    currentStep = Math.max(0, Math.min(index, pages.length - 1));
    pages.forEach((page, pageIndex) => page.classList.toggle("active", pageIndex === currentStep));
    stepLinks.forEach((link, linkIndex) => {
      link.classList.toggle("active", linkIndex === currentStep);
      link.classList.toggle("completed", completed.has(linkIndex));
      if (linkIndex === currentStep) link.setAttribute("aria-current", "step");
      else link.removeAttribute("aria-current");
    });

    doneCheckbox.checked = completed.has(currentStep);
    prevButton.disabled = currentStep === 0;
    nextButton.disabled = currentStep === pages.length - 1;
    nextButton.textContent = currentStep === pages.length - 2 ? "Finalizar →" : "Siguiente →";
    stepCounter.textContent = `${currentStep + 1} / ${pages.length}`;
    progressLabel.textContent = `Paso ${currentStep + 1} de ${pages.length}`;
    document.title = `${currentStep + 1}. ${pages[currentStep].dataset.title} · TinyPrice Codelab`;

    const navigated = (currentStep / (pages.length - 1)) * 100;
    progressValue.style.width = `${navigated}%`;
    const completion = Math.round((completed.size / pages.length) * 100);
    progressPercent.textContent = `${completion}%`;

    if (!options.keepHash) history.replaceState(null, "", `#step-${currentStep}`);
    if (!options.keepScroll) window.scrollTo({ top: 0, behavior: options.instant ? "auto" : "smooth" });
    closeMenu();
    writeState();
  }

  function setComplete(step, value) {
    if (value) completed.add(step);
    else completed.delete(step);
    showStep(currentStep, { keepScroll: true, keepHash: true, instant: true });
  }

  function closeMenu() {
    lessonNav.classList.remove("open");
    navScrim.classList.remove("open");
    menuButton.setAttribute("aria-expanded", "false");
  }

  function openMenu() {
    lessonNav.classList.add("open");
    navScrim.classList.add("open");
    menuButton.setAttribute("aria-expanded", "true");
  }

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove("show"), 1800);
  }

  links.forEach((link) => link.addEventListener("click", (event) => {
    event.preventDefault();
    showStep(Number(link.dataset.stepLink));
  }));

  prevButton.addEventListener("click", () => showStep(currentStep - 1));
  nextButton.addEventListener("click", () => {
    setComplete(currentStep, true);
    showStep(currentStep + 1);
  });
  doneCheckbox.addEventListener("change", () => setComplete(currentStep, doneCheckbox.checked));

  menuButton.addEventListener("click", () => {
    lessonNav.classList.contains("open") ? closeMenu() : openMenu();
  });
  navScrim.addEventListener("click", closeMenu);

  document.addEventListener("keydown", (event) => {
    if (["INPUT", "TEXTAREA", "SELECT"].includes(document.activeElement?.tagName)) return;
    if (event.key === "ArrowRight" && currentStep < pages.length - 1) showStep(currentStep + 1);
    if (event.key === "ArrowLeft" && currentStep > 0) showStep(currentStep - 1);
    if (event.key === "Escape") closeMenu();
  });

  document.querySelectorAll("pre").forEach((pre) => {
    const button = document.createElement("button");
    button.className = "copy-button";
    button.type = "button";
    button.textContent = "Copiar";
    button.setAttribute("aria-label", "Copiar bloque de código");
    button.addEventListener("click", async () => {
      const code = pre.querySelector("code")?.innerText || pre.innerText;
      try {
        await navigator.clipboard.writeText(code);
        button.textContent = "Copiado ✓";
        showToast("Código copiado");
        setTimeout(() => { button.textContent = "Copiar"; }, 1600);
      } catch {
        showToast("No se pudo copiar; selecciona el código manualmente");
      }
    });
    pre.prepend(button);
  });

  document.querySelectorAll("[data-qa]").forEach((checkbox) => {
    checkbox.checked = qa.has(checkbox.dataset.qa);
    checkbox.addEventListener("change", () => {
      checkbox.checked ? qa.add(checkbox.dataset.qa) : qa.delete(checkbox.dataset.qa);
      writeState();
    });
  });

  const preferredTheme = saved.theme || (matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
  document.documentElement.dataset.theme = preferredTheme;
  themeButton.addEventListener("click", () => {
    document.documentElement.dataset.theme = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
    writeState();
  });

  completeCodelab?.addEventListener("click", () => {
    pages.forEach((_, index) => completed.add(index));
    showStep(pages.length - 1, { keepScroll: true, keepHash: true });
    completeCodelab.textContent = "¡Completado! ✓";
    showToast("Codelab completado al 100%");
  });

  window.addEventListener("hashchange", () => {
    const index = stepFromHash();
    if (index !== null && index !== currentStep) showStep(index, { keepHash: true });
  });

  displayMode();
  showStep(stepFromHash() ?? (urlMode ? 0 : saved.currentStep) ?? 0, { keepHash: true, keepScroll: true, instant: true });
})();
