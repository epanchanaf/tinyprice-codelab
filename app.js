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

  const mobileMode = document.getElementById("mobileMode");
  const modeButtons = document.querySelectorAll("[data-mode]");
  const modeKey = "tinyprice-codelab-mode";
  const urlMode = location.protocol === "file:" ? null : new URLSearchParams(location.search).get("modo");
  const modes = new Map([
    ["local", "Docker local"],
    ["nube", "Supabase Cloud"],
    ["google", "Google Cloud Run"],
  ]);
  function getSetting(key) {
    try { return localStorage.getItem(key); } catch { return null; }
  }
  const selectedMode = urlMode ?? getSetting(modeKey);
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
    try {
      localStorage.setItem(modeKey, mode);
      localStorage.setItem("tinyprice-theme", document.documentElement.dataset.theme);
      localStorage.setItem(storageKey + "-" + mode, JSON.stringify({
        currentStep,
        completed: [...completed],
        qa: [...qa],
      }));
    } catch {
      // Navigation also works when browser storage is disabled.
    }
  }

  function displayMode() {
    mobileMode.value = mode;
    modeButtons.forEach((button) => {
      button.setAttribute("aria-pressed", String(button.dataset.mode === mode));
    });
    document.querySelectorAll("[data-route]").forEach((block) => {
      block.hidden = block.dataset.route !== mode;
    });
    document.querySelectorAll("[data-qa]").forEach((box) => {
      box.checked = qa.has(box.dataset.qa);
    });

  }

  modeButtons.forEach((button) => button.addEventListener("click", () => {
    selectMode(button.dataset.mode, Boolean(button.closest(".route-options")));
  }));
  mobileMode.addEventListener("change", () => selectMode(mobileMode.value));

  function selectMode(nextMode, keepScroll = false) {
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
    showStep(currentStep, { instant: true, keepScroll });
    showToast(modes.get(mode));
  }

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

    document.body.classList.toggle("is-intro", currentStep === 0);
    doneCheckbox.checked = completed.has(currentStep);
    const pending = firstPendingLesson();
    completeCodelab.textContent = pending >= 0
      ? `Revisar paso ${pending + 1} →`
      : completed.has(pages.length - 1) ? "¡Completado! ✓" : "Completar codelab";
    const start = document.getElementById("startLab");
    start.firstChild.textContent = completed.has(0) ? "Continuar " : "Empezar el codelab ";
    prevButton.disabled = currentStep === 0;
    nextButton.disabled = currentStep === pages.length - 1;
    nextButton.textContent = currentStep === pages.length - 2 ? "Finalizar →" : "Siguiente →";
    stepCounter.textContent = `${currentStep + 1} / ${pages.length}`;
    progressLabel.textContent = `Paso ${currentStep + 1} de ${pages.length}`;
    document.title = `${currentStep + 1}. ${pages[currentStep].dataset.title} · TinyPrice Codelab`;


    const completion = Math.round((completed.size / pages.length) * 100);
    progressValue.style.width = `${completion}%`;
    progressPercent.textContent = `${completion}%`;

    if (!options.keepHash) history.replaceState(null, "", `#step-${currentStep}`);
    closeMenu();
    if (!options.keepScroll) {
      document.getElementById("lesson-content").focus({ preventScroll: true });
      window.scrollTo({ top: 0, behavior: "instant" });
    }
    const link = stepLinks[currentStep];
    if (lessonNav.clientHeight && (link.offsetTop < lessonNav.scrollTop ||
        link.offsetTop + link.offsetHeight > lessonNav.scrollTop + lessonNav.clientHeight)) {
      lessonNav.scrollTop = Math.max(0, link.offsetTop - lessonNav.clientHeight / 2);
    }
    writeState();
  }

  function setComplete(step, value) {
    if (value) completed.add(step);
    else completed.delete(step);
    showStep(currentStep, { keepScroll: true, keepHash: true, instant: true });
  }

  function closeMenu() {
    document.body.classList.remove("menu-visible");
    document.getElementById("lesson-content").inert = false;
    lessonNav.classList.remove("open");
    navScrim.classList.remove("open");
    menuButton.setAttribute("aria-expanded", "false");
  }

  function openMenu() {
    document.body.classList.add("menu-visible");
    document.getElementById("lesson-content").inert = true;
    lessonNav.classList.add("open");
    navScrim.classList.add("open");
    menuButton.setAttribute("aria-expanded", "true");
    stepLinks[currentStep].focus();
  }

  function dismissMenu() {
    closeMenu();
    menuButton.focus();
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
  nextButton.addEventListener("click", () => showStep(currentStep + 1));
  document.getElementById("startLab").addEventListener("click", () => {
    if (!completed.has(0)) {
      const intro = document.getElementById("modalidades");
      intro.querySelector("h2").focus({ preventScroll: true });
      intro.scrollIntoView();
      return;
    }
    const pending = pages.findIndex((_, i) => i > 0 && !completed.has(i));
    showStep(pending === -1 ? pages.length - 1 : pending);
  });
  doneCheckbox.addEventListener("change", () => setComplete(currentStep, doneCheckbox.checked));

  menuButton.addEventListener("click", () => {
    lessonNav.classList.contains("open") ? closeMenu() : openMenu();
  });
  navScrim.addEventListener("click", dismissMenu);
  document.getElementById("closeNav").addEventListener("click", dismissMenu);

  document.addEventListener("keydown", (event) => {
    if (lessonNav.classList.contains("open")) {
      if (event.key === "Escape") dismissMenu();
      if (event.key === "Tab") {
        const stops = lessonNav.querySelectorAll("a, button");
        const first = stops[0];
        const last = stops[stops.length - 1];
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first.focus();
        }
      }
      return;
    }
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey ||
        document.activeElement?.closest("input, textarea, select, pre, [contenteditable]")) return;
    if (event.key === "ArrowRight" && currentStep < pages.length - 1) showStep(currentStep + 1);
    if (event.key === "ArrowLeft" && currentStep > 0) showStep(currentStep - 1);

  });

  document.querySelectorAll("pre").forEach((pre) => {
    const code = pre.querySelector("code");
    const toolbar = document.createElement("span");
    toolbar.className = "code-tools";
    toolbar.textContent = code.className.replace("language-", "").replace("shell", "Terminal");
    code.tabIndex = 0;
    const button = document.createElement("button");
    button.className = "copy-button";
    button.type = "button";
    button.textContent = "Copiar";
    button.setAttribute("aria-label", "Copiar bloque de código");
    button.addEventListener("click", async () => {

      try {
        await navigator.clipboard.writeText(code.textContent);
        button.textContent = "Copiado ✓";
        showToast("Código copiado");
        setTimeout(() => { button.textContent = "Copiar"; }, 1600);
      } catch {
        const selection = window.getSelection();
        selection.selectAllChildren(code);
        showToast("Código seleccionado. Usa Ctrl+C o ⌘C para copiarlo.");
      }
    });
    toolbar.append(button);
    pre.prepend(toolbar);
  });

  document.querySelectorAll("[data-qa]").forEach((checkbox) => {
    checkbox.checked = qa.has(checkbox.dataset.qa);
    checkbox.addEventListener("change", () => {
      checkbox.checked ? qa.add(checkbox.dataset.qa) : qa.delete(checkbox.dataset.qa);
      writeState();
    });
  });

  const preferredTheme = getSetting("tinyprice-theme") || saved.theme || (matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
  function applyTheme(theme) {
    document.documentElement.dataset.theme = theme;
    themeButton.title = theme === "dark" ? "Modo claro" : "Modo oscuro";
    themeButton.setAttribute("aria-label", themeButton.title);
    document.querySelector('meta[name="theme-color"]').content = theme === "dark" ? "#131416" : "#ffffff";
  }
  applyTheme(preferredTheme);
  themeButton.addEventListener("click", () => {
    applyTheme(document.documentElement.dataset.theme === "dark" ? "light" : "dark");
    writeState();
  });

  function firstPendingLesson() {
    return pages.findIndex((_, i) => i < pages.length - 1 && !completed.has(i));
  }

  completeCodelab.addEventListener("click", () => {
    const pending = firstPendingLesson();
    if (pending >= 0) return showStep(pending);
    setComplete(pages.length - 1, true);
    showToast("Codelab completado al 100%");
  });

  window.addEventListener("hashchange", () => {
    const index = stepFromHash();
    if (index !== null && index !== currentStep) showStep(index, { keepHash: true });
  });

  displayMode();
  showStep(stepFromHash() ?? (urlMode ? 0 : saved.currentStep) ?? 0, { keepHash: true, keepScroll: true, instant: true });
})();
