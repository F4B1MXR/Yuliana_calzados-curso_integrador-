document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("ventaForm");
    const cart = new Map();
    const cartItems = document.getElementById("productosVenta");
    const hiddenFields = document.getElementById("camposVenta");
    const emptyMessage = document.getElementById("carritoVacio");
    const countLabel = document.getElementById("cantidadProductos");
    const submitButton = document.getElementById("registrarVenta");
    const cajaActual = document.getElementById("cajaActual");
    const hasOpenCaja = cajaActual !== null
        && cajaActual.dataset.cajaAbierta === "true";
    const cashFields = document.getElementById("efectivoCampos");
    const cashInput = document.getElementById("montoRecibido");
    const changeBox = document.getElementById("vueltoVenta");
    const searchInput = document.getElementById("busquedaProducto");
    const noResults = document.getElementById("sinResultados");
    const variationModalElement =
        document.getElementById("modalSeleccionVariacion");
    const variationModal =
        bootstrap.Modal.getOrCreateInstance(variationModalElement);
    const variationProductName =
        document.getElementById("nombreProductoVariacion");
    const variationSizeOptions =
        document.getElementById("tallasVariacionModal");
    const variationColorOptions =
        document.getElementById("coloresVariacionModal");
    const variationColorPrompt =
        document.getElementById("avisoColorVariacionModal");
    const variationSizeError =
        document.getElementById("errorTallaVariacionModal");
    const variationColorError =
        document.getElementById("errorColorVariacionModal");
    const variationStock =
        document.getElementById("stockVariacionModal");
    let activeProductCard = null;
    let activeVariationSelect = null;
    let selectedVariationSize = "";
    let selectedVariationColor = "";

    const formatMoney = (cents) => new Intl.NumberFormat("es-PE", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }).format(cents / 100);

    const cartTotal = () => [...cart.values()].reduce(
        (total, item) => total + item.priceCents * item.quantity,
        0
    );

    const updateCash = () => {
        const total = cartTotal();
        const hasReceived = cashInput.value !== "";
        const received = hasReceived
            ? Math.round(Number(cashInput.value) * 100)
            : 0;
        const change = received - total;
        const isShort = hasReceived && change < 0;

        changeBox.classList.toggle("is-short", isShort);
        changeBox.querySelector("span").textContent = isShort ? "Falta" : "Vuelto";
        changeBox.querySelector("strong").textContent =
            `S/ ${formatMoney(hasReceived ? Math.abs(change) : 0)}`;
        cashInput.setCustomValidity(
            cashInput.value !== "" && isShort
                ? "El monto recibido no cubre el total de la venta."
                : ""
        );
    };

    const createHiddenField = (name, value) => {
        const input = document.createElement("input");
        input.type = "hidden";
        input.name = name;
        input.value = value;
        hiddenFields.append(input);
    };

    const renderCart = () => {
        cartItems.replaceChildren();
        hiddenFields.replaceChildren();
        emptyMessage.classList.toggle("d-none", cart.size > 0);
        countLabel.textContent =
            `${cart.size} ${cart.size === 1 ? "producto" : "productos"}`;
        submitButton.disabled = cart.size === 0 || !hasOpenCaja;

        let total = 0;
        for (const [id, item] of cart) {
            const subtotal = item.priceCents * item.quantity;
            total += subtotal;

            const row = document.createElement("article");
            row.className = "pos-cart-row";

            if (item.image) {
                const image = document.createElement("img");
                image.className = "pos-cart-image";
                image.src = item.image;
                image.alt = "";
                row.append(image);
            } else {
                const placeholder = document.createElement("span");
                placeholder.className = "pos-cart-image pos-product-placeholder";
                placeholder.setAttribute("aria-hidden", "true");
                placeholder.innerHTML = '<i class="bi bi-image"></i>';
                row.append(placeholder);
            }

            const description = document.createElement("div");
            description.className = "pos-cart-description";

            const name = document.createElement("strong");
            name.textContent = item.name;
            description.append(name);

            const variation = document.createElement("small");
            variation.textContent = `Talla ${item.size} · ${item.color}`;
            description.append(variation);

            const quantityControl = document.createElement("div");
            quantityControl.className = "pos-quantity-control";

            const decrease = document.createElement("button");
            decrease.type = "button";
            decrease.textContent = "−";
            decrease.setAttribute("aria-label", `Reducir ${item.name}`);
            decrease.addEventListener("click", () => updateQuantity(id, -1));

            const quantity = document.createElement("span");
            quantity.textContent = item.quantity;

            const increase = document.createElement("button");
            increase.type = "button";
            increase.textContent = "+";
            increase.setAttribute("aria-label", `Aumentar ${item.name}`);
            increase.disabled = item.quantity >= item.stock;
            increase.addEventListener("click", () => updateQuantity(id, 1));

            quantityControl.append(decrease, quantity, increase);
            description.append(quantityControl);
            row.append(description);

            const price = document.createElement("span");
            price.className = "pos-cart-price";
            price.textContent = `S/ ${formatMoney(subtotal)}`;
            row.append(price);

            const remove = document.createElement("button");
            remove.type = "button";
            remove.className = "pos-remove-button";
            remove.setAttribute("aria-label", `Quitar ${item.name}`);
            remove.innerHTML = '<i class="bi bi-trash3"></i>';
            remove.addEventListener("click", () => {
                cart.delete(id);
                renderCart();
            });
            row.append(remove);

            cartItems.append(row);
            createHiddenField("idVariaciones", id);
            createHiddenField("cantidades", item.quantity);
        }

        document.getElementById("subtotalVenta").textContent =
            `S/ ${formatMoney(total)}`;
        document.getElementById("totalVenta").textContent =
            `S/ ${formatMoney(total)}`;
        updateCash();
    };

    const updateQuantity = (id, difference) => {
        const item = cart.get(id);
        const nextQuantity = item.quantity + difference;

        if (nextQuantity < 1) {
            cart.delete(id);
        } else if (nextQuantity <= item.stock) {
            item.quantity = nextQuantity;
        }
        renderCart();
    };

    const clearVariationError = (select, error) => {
        select.classList.remove("is-invalid");
        select.removeAttribute("aria-invalid");
        error.textContent = "";
        error.classList.add("d-none");
    };

    const showVariationError = (select, error, message) => {
        select.classList.add("is-invalid");
        select.setAttribute("aria-invalid", "true");
        error.textContent = message;
        error.classList.remove("d-none");
    };

    const renderVariationOptions = (container, values, selected, onSelect) => {
        container.replaceChildren();

        values.forEach((value) => {
            const button = document.createElement("button");
            const isSelected = value === selected;
            button.type = "button";
            button.className = isSelected
                ? "btn btn-sm btn-dark variant-choice"
                : "btn btn-sm btn-outline-secondary variant-choice";
            button.textContent = value;
            button.dataset.optionValue = value;
            button.setAttribute("aria-pressed", String(isSelected));
            button.addEventListener("click", () => onSelect(value));
            container.append(button);
        });
    };

    const selectVariationOption = (container, selected) => {
        container.querySelectorAll("[data-option-value]").forEach((button) => {
            const isSelected = button.dataset.optionValue === selected;
            button.classList.toggle("btn-dark", isSelected);
            button.classList.toggle("btn-outline-secondary", !isSelected);
            button.setAttribute("aria-pressed", String(isSelected));
        });
    };

    const availableVariations = () => Array.from(
        activeVariationSelect.options
    ).filter((option) => option.value !== "");

    const findSelectedVariation = () => availableVariations().find((option) =>
        option.dataset.talla === selectedVariationSize
            && option.dataset.color === selectedVariationColor
    );

    const updateVariationColors = () => {
        clearVariationError(variationColorOptions, variationColorError);
        selectedVariationColor = "";
        variationStock.textContent = "";
        variationStock.classList.add("d-none");
        variationColorOptions.replaceChildren();

        if (!selectedVariationSize) {
            variationColorPrompt.querySelector("span").textContent =
                "Selecciona una talla para ver los colores disponibles";
            variationColorPrompt.classList.remove("d-none");
            variationColorOptions.classList.add("d-none");
            return;
        }

        const colors = Array.from(new Set(
            availableVariations()
                .filter((option) =>
                    option.dataset.talla === selectedVariationSize
                )
                .map((option) => option.dataset.color)
        ));

        variationColorPrompt.querySelector("span").textContent = colors.length
            ? "Elige el color disponible para esta talla"
            : "No hay colores disponibles para esta talla";
        variationColorPrompt.classList.toggle("d-none", colors.length > 0);
        variationColorOptions.classList.toggle("d-none", colors.length === 0);
        renderVariationOptions(
            variationColorOptions,
            colors,
            selectedVariationColor,
            (color) => {
                selectedVariationColor = color;
                selectVariationOption(variationColorOptions, color);
                clearVariationError(
                    variationColorOptions,
                    variationColorError
                );
                const variation = findSelectedVariation();
                if (variation) {
                    variationStock.textContent =
                        `Disponibles: ${variation.dataset.stock} unidad(es).`;
                    variationStock.classList.remove("d-none");
                }
            }
        );
    };

    document.querySelectorAll("[data-variation-select]").forEach((select) => {
        const card = select.closest(".pos-product-card");
        const addButton = card.querySelector("[data-add-product]");

        addButton.addEventListener("click", () => {
            activeProductCard = card;
            activeVariationSelect = select;
            variationProductName.textContent =
                card.querySelector(".pos-product-info h2").textContent;
            selectedVariationSize = "";
            selectedVariationColor = "";
            clearVariationError(variationSizeOptions, variationSizeError);
            const sizes = Array.from(new Set(
                availableVariations().map((option) => option.dataset.talla)
            ));
            renderVariationOptions(
                variationSizeOptions,
                sizes,
                selectedVariationSize,
                (size) => {
                    selectedVariationSize = size;
                    selectVariationOption(variationSizeOptions, size);
                    clearVariationError(
                        variationSizeOptions,
                        variationSizeError
                    );
                    updateVariationColors();
                }
            );
            updateVariationColors();
            variationModal.show();
        });
    });

    document.getElementById("confirmarVariacion").addEventListener(
        "click",
        () => {
            let valid = true;

            if (!selectedVariationSize) {
                showVariationError(
                    variationSizeOptions,
                    variationSizeError,
                    "Selecciona una talla para continuar."
                );
                valid = false;
            } else {
                clearVariationError(
                    variationSizeOptions,
                    variationSizeError
                );
            }

            if (!selectedVariationColor) {
                showVariationError(
                    variationColorOptions,
                    variationColorError,
                    selectedVariationSize
                        ? "Selecciona un color para continuar."
                        : "Primero selecciona una talla para ver los colores."
                );
                valid = false;
            } else {
                clearVariationError(
                    variationColorOptions,
                    variationColorError
                );
            }

            if (!valid) {
                return;
            }

            const option = findSelectedVariation();
            if (!option) {
                showVariationError(
                    variationColorOptions,
                    variationColorError,
                    "La combinación seleccionada no está disponible. Elige otra."
                );
                return;
            }

            const id = option.value;
            const stock = Number(option.dataset.stock);
            const existing = cart.get(id);

            if (existing && existing.quantity >= stock) {
                showVariationError(
                    variationColorOptions,
                    variationColorError,
                    "Ya agregaste todas las unidades disponibles de esta talla y color."
                );
                return;
            }

            if (existing) {
                existing.quantity += 1;
            } else {
                cart.set(id, {
                    name: activeProductCard
                        .querySelector(".pos-product-info h2").textContent,
                    image: activeProductCard.querySelector("img")?.src || "",
                    size: option.dataset.talla,
                    color: option.dataset.color,
                    stock,
                    priceCents: Math.round(
                        Number(activeProductCard.dataset.price) * 100
                    ),
                    quantity: 1
                });
            }

            renderCart();
            variationModal.hide();
        }
    );

    variationModalElement.addEventListener("hidden.bs.modal", () => {
        activeProductCard = null;
        activeVariationSelect = null;
        selectedVariationSize = "";
        selectedVariationColor = "";
        variationProductName.textContent = "";
        variationSizeOptions.replaceChildren();
        clearVariationError(variationSizeOptions, variationSizeError);
        variationColorOptions.replaceChildren();
        variationColorOptions.classList.add("d-none");
        clearVariationError(variationColorOptions, variationColorError);
        variationColorPrompt.querySelector("span").textContent =
            "Selecciona una talla para ver los colores disponibles";
        variationColorPrompt.classList.remove("d-none");
        variationStock.textContent = "";
        variationStock.classList.add("d-none");
    });

    const filterProducts = () => {
        const query = searchInput.value.trim().toLocaleLowerCase("es");
        let visibleCount = 0;

        document.querySelectorAll(".pos-product-card").forEach((card) => {
            const visible = card.dataset.search.includes(query);
            card.classList.toggle("d-none", !visible);
            visibleCount += visible ? 1 : 0;
        });
        noResults.classList.toggle("d-none", visibleCount > 0);
    };

    searchInput.addEventListener("input", filterProducts);
    document.getElementById("buscarProducto").addEventListener("click", filterProducts);
    document.getElementById("limpiarVenta").addEventListener("click", () => {
        cart.clear();
        renderCart();
    });

    document.querySelectorAll('input[name="metodoPagoFis"]').forEach((radio) => {
        radio.addEventListener("change", () => {
            const isCash = radio.checked && radio.value === "Efectivo";
            cashFields.classList.toggle("d-none", !isCash);
            cashInput.required = isCash;
            if (!isCash) {
                cashInput.setCustomValidity("");
            } else {
                updateCash();
            }
        });
    });

    cashInput.addEventListener("input", updateCash);

    form.addEventListener("submit", (event) => {
        if (cart.size === 0) {
            event.preventDefault();
            emptyMessage.focus();
            return;
        }

        const selectedMethod = form.querySelector(
            'input[name="metodoPagoFis"]:checked'
        );
        if (selectedMethod?.value === "Efectivo") {
            updateCash();
            if (!cashInput.value || !cashInput.checkValidity()) {
                event.preventDefault();
                cashInput.reportValidity();
            }
        }
    });

    renderCart();
});
