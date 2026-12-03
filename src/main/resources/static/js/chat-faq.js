(function () {
  const script = document.currentScript;

  if (!script || document.querySelector(".chat-faq-widget")
      || document.body.classList.contains("admin-body")
      || document.querySelector(".admin-sidebar")) {
    return;
  }

  const stylesheet = document.createElement("link");
  stylesheet.rel = "stylesheet";
  stylesheet.href = new URL("../css/chat-faq.css", script.src).href;
  document.head.append(stylesheet);

  const widget = document.createElement("div");
  widget.className = "chat-faq-widget";
  widget.innerHTML = `
    <section class="chat-faq-panel" id="chatFaqPanel" role="dialog" aria-label="Preguntas frecuentes" hidden>
      <header class="chat-faq-header">
        <div>
          <strong>Yuliana Calzados</strong>
          <span>Asistente de ayuda</span>
        </div>
        <button class="chat-faq-close" type="button" aria-label="Cerrar chat">&times;</button>
      </header>
      <div class="chat-faq-messages" role="log" aria-live="polite" aria-relevant="additions"></div>
      <form class="chat-faq-form">
        <label class="visually-hidden" for="chatFaqInput">Escribe tu pregunta</label>
        <input id="chatFaqInput" name="question" type="text" placeholder="Escribe tu pregunta..." autocomplete="off" required>
        <button type="submit" aria-label="Enviar pregunta">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 11.5 21 3l-6.8 18-3.1-7.1L3 11.5Zm8.1 2.4L21 3" /></svg>
        </button>
      </form>
    </section>
    <button class="chat-faq-launcher" type="button" aria-expanded="false" aria-controls="chatFaqPanel">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5 8 8 0 0 1-3.3-.7L4 20l1.5-4A7.5 7.5 0 1 1 20 11.5Z" /><path d="M8 11.5h.01M12.5 11.5h.01M17 11.5h.01" /></svg>
      <span>¿Necesitas ayuda?</span>
    </button>
  `;
  document.body.append(widget);

  const launcher = widget.querySelector(".chat-faq-launcher");
  const panel = widget.querySelector(".chat-faq-panel");
  const closeButton = widget.querySelector(".chat-faq-close");
  const messages = widget.querySelector(".chat-faq-messages");
  const form = widget.querySelector(".chat-faq-form");
  const input = widget.querySelector("#chatFaqInput");
  let faq = null;

  function addMessage(text, sender) {
    const bubble = document.createElement("div");
    bubble.className = `chat-faq-message chat-faq-message--${sender}`;
    bubble.textContent = text;
    messages.append(bubble);
    messages.scrollTop = messages.scrollHeight;
  }

  function addOptions() {
    if (!faq) {
      return;
    }

    const options = document.createElement("div");
    options.className = "chat-faq-options";

    faq.categories.forEach((category) => {
      const button = document.createElement("button");
      button.className = "chat-faq-option";
      button.type = "button";
      button.textContent = category.label;
      button.addEventListener("click", () => sendMessage(category.question, category));
      options.append(button);
    });

    messages.append(options);
    messages.scrollTop = messages.scrollHeight;
  }

  function normalize(value) {
    return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
  }

  function findCategory(question) {
    if (!faq) {
      return null;
    }

    const normalizedQuestion = normalize(question);
    return faq.categories.find((category) => {
      const terms = [category.id, category.label, category.question, ...category.keywords];
      return terms.some((term) => normalizedQuestion.includes(normalize(term)));
    });
  }

  function sendMessage(question, selectedCategory) {
    const trimmedQuestion = question.trim();
    if (!trimmedQuestion) {
      return;
    }

    messages.querySelectorAll(".chat-faq-options").forEach((options) => options.remove());
    addMessage(trimmedQuestion, "user");
    const category = selectedCategory || findCategory(trimmedQuestion);
    addMessage(category ? category.answer : (faq ? faq.fallback : "No se pudieron cargar las preguntas frecuentes. Escríbenos por WhatsApp al 960 395 394."), "assistant");
    addOptions();
  }

  function setOpen(open) {
    panel.hidden = !open;
    launcher.setAttribute("aria-expanded", String(open));
    if (open) {
      input.focus();
    } else {
      launcher.focus();
    }
  }

  launcher.addEventListener("click", () => setOpen(panel.hidden));
  closeButton.addEventListener("click", () => setOpen(false));
  form.addEventListener("submit", (event) => {
    event.preventDefault();
    sendMessage(input.value);
    form.reset();
    input.focus();
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !panel.hidden) {
      setOpen(false);
    }
  });

  fetch(new URL("../data/chat-faq.json", script.src))
    .then((response) => {
      if (!response.ok) {
        throw new Error(`No se pudo cargar el archivo de preguntas frecuentes (${response.status}).`);
      }
      return response.json();
    })
    .then((data) => {
      if (!data || !Array.isArray(data.categories) || !data.fallback) {
        throw new Error("El archivo de preguntas frecuentes tiene un formato inválido.");
      }
      faq = data;
      addMessage(faq.welcome, "assistant");
      addOptions();
    })
    .catch((error) => {
      console.error("Error al iniciar el chat de preguntas frecuentes:", error);
      addMessage("No se pudieron cargar las preguntas frecuentes. Escríbenos por WhatsApp al 960 395 394.", "assistant");
    });
})();
