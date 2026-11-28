document.querySelectorAll(".btn-toggle-password").forEach((button) => {
  const input = document.getElementById(button.dataset.target);
  const icon = button.querySelector("i");

  if (!input || !icon) {
    return;
  }

  button.addEventListener("click", () => {
    const showPassword = input.type === "password";

    input.type = showPassword ? "text" : "password";
    button.setAttribute("aria-label", showPassword ? "Ocultar contraseña" : "Mostrar contraseña");
    button.setAttribute("aria-pressed", String(showPassword));
    icon.classList.toggle("bi-eye", !showPassword);
    icon.classList.toggle("bi-eye-slash", showPassword);
  });
});
