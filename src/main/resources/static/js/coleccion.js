document.addEventListener("DOMContentLoaded", function () {
    const filtros = document.querySelectorAll(".filtro-categoria");
    const productos = document.querySelectorAll(".tarjeta-producto");
    const variaciones = document.querySelectorAll("#variacionesCatalogo [data-producto-id]");
    const filtroTallas = document.getElementById("filtrosTallas");
    const filtroColores = document.getElementById("filtrosColores");
    const precioDesde = document.getElementById("precioDesde");
    const precioHasta = document.getElementById("precioHasta");
    const limpiarFiltros = document.getElementById("limpiarFiltros");
    const resultadoProductos = document.getElementById("resultadoProductos");
    const sinResultados = document.getElementById("sinResultados");

    if (!productos.length || !filtroTallas || !filtroColores) {
        return;
    }

    const variacionesPorProducto = new Map();
    const tallas = new Map();
    const colores = new Map();

    variaciones.forEach(function (variacion) {
        const productoId = variacion.dataset.productoId;
        const talla = variacion.dataset.talla.trim();
        const color = variacion.dataset.color.trim();

        if (!variacionesPorProducto.has(productoId)) {
            variacionesPorProducto.set(productoId, []);
        }

        variacionesPorProducto.get(productoId).push({
            talla: normalizar(talla),
            color: normalizar(color)
        });

        if (talla) {
            tallas.set(normalizar(talla), talla);
        }
        if (color) {
            colores.set(normalizar(color), color);
        }
    });

    crearOpciones(filtroTallas, Array.from(tallas.entries()), "talla");
    crearOpciones(filtroColores, Array.from(colores.entries()), "color");

    const precios = Array.from(productos, function (producto) {
        return Number(producto.dataset.precio);
    }).filter(Number.isFinite);
    const precioMinimo = Math.min(...precios);
    const precioMaximo = Math.max(...precios);
    const precioMinimoInicial = precioMinimo.toFixed(2);
    const precioMaximoInicial = precioMaximo.toFixed(2);

    precioDesde.min = precioMinimoInicial;
    precioDesde.max = precioMaximoInicial;
    precioDesde.value = precioMinimoInicial;
    precioHasta.min = precioMinimoInicial;
    precioHasta.max = precioMaximoInicial;
    precioHasta.value = precioMaximoInicial;

    let categoriaSeleccionada = "todas";

    function actualizarProductos() {
        const tallasSeleccionadas = new Set(
            Array.from(filtroTallas.querySelectorAll("input:checked"), function (input) {
                return input.value;
            })
        );
        const coloresSeleccionados = new Set(
            Array.from(filtroColores.querySelectorAll("input:checked"), function (input) {
                return input.value;
            })
        );
        const minimo = precioDesde.value === "" ? precioMinimo : Number(precioDesde.value);
        const maximo = precioHasta.value === "" ? precioMaximo : Number(precioHasta.value);
        let visibles = 0;

        productos.forEach(function (tarjeta) {
            const precio = Number(tarjeta.dataset.precio);
            const variacionesProducto = variacionesPorProducto.get(tarjeta.dataset.productoId) || [];
            const coincideCategoria = categoriaSeleccionada === "todas"
                || tarjeta.dataset.categoria === categoriaSeleccionada;
            const coincidePrecio = precio >= minimo && precio <= maximo;
            const coincideVariacion = (!tallasSeleccionadas.size && !coloresSeleccionados.size)
                || variacionesProducto.some(function (variacion) {
                    return (!tallasSeleccionadas.size || tallasSeleccionadas.has(variacion.talla))
                        && (!coloresSeleccionados.size || coloresSeleccionados.has(variacion.color));
                });
            const mostrar = coincideCategoria && coincidePrecio && coincideVariacion;

            tarjeta.classList.toggle("d-none", !mostrar);
            visibles += mostrar ? 1 : 0;
        });

        resultadoProductos.textContent = `Mostrando ${visibles} de ${productos.length} productos`;
        sinResultados.classList.toggle("d-none", visibles > 0);
    }

    filtros.forEach(function (filtro) {
        filtro.addEventListener("click", function () {
            categoriaSeleccionada = filtro.dataset.categoria;

            filtros.forEach(function (boton) {
                const seleccionado = boton === filtro;
                boton.classList.toggle("btn-dark", seleccionado);
                boton.classList.toggle("btn-outline-dark", !seleccionado);
                boton.classList.toggle("active", seleccionado);
            });

            actualizarProductos();
        });
    });

    filtroTallas.addEventListener("change", actualizarProductos);
    filtroColores.addEventListener("change", actualizarProductos);
    precioDesde.addEventListener("input", actualizarProductos);
    precioHasta.addEventListener("input", actualizarProductos);

    limpiarFiltros.addEventListener("click", function () {
        filtroTallas.querySelectorAll("input:checked").forEach(function (input) {
            input.checked = false;
        });
        filtroColores.querySelectorAll("input:checked").forEach(function (input) {
            input.checked = false;
        });
        precioDesde.value = precioMinimoInicial;
        precioHasta.value = precioMaximoInicial;
        categoriaSeleccionada = "todas";

        filtros.forEach(function (boton) {
            const seleccionado = boton.dataset.categoria === "todas";
            boton.classList.toggle("btn-dark", seleccionado);
            boton.classList.toggle("btn-outline-dark", !seleccionado);
            boton.classList.toggle("active", seleccionado);
        });

        actualizarProductos();
    });

    actualizarProductos();

    function crearOpciones(contenedor, opciones, tipo) {
        contenedor.replaceChildren();

        if (!opciones.length) {
            const mensaje = document.createElement("span");
            mensaje.className = "small text-secondary";
            mensaje.textContent = `No hay ${tipo === "talla" ? "tallas" : "colores"} disponibles`;
            contenedor.appendChild(mensaje);
            return;
        }

        opciones.sort(function (a, b) {
            return a[1].localeCompare(b[1], "es", { numeric: true, sensitivity: "base" });
        });

        opciones.forEach(function (opcion, indice) {
            const id = `filtro-${tipo}-${indice}`;
            const elemento = document.createElement("div");
            elemento.className = "form-check";

            const input = document.createElement("input");
            input.className = "form-check-input";
            input.type = "checkbox";
            input.id = id;
            input.value = opcion[0];

            const etiqueta = document.createElement("label");
            etiqueta.className = "form-check-label";
            etiqueta.htmlFor = id;
            etiqueta.textContent = opcion[1];

            elemento.append(input, etiqueta);
            contenedor.appendChild(elemento);
        });
    }

    function normalizar(valor) {
        return valor.toLocaleLowerCase("es").trim();
    }
});
