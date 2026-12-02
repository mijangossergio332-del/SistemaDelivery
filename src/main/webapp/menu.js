"use strict";

const API = {
    productos: "productos",
    pedidos: "pedidos",
    usuarios: "usuarios",
    login: "login"
};

const TARIFA_ENVIO_ESTIMADA = 35.00;

const CLAVE_CARRITO = "carritoDulcePlacerV2";

const estado = {
    productos: [],
    categorias: [],
    categoriaActual: "Todos",
    busqueda: "",
    orden: "predeterminado",
    carrito: [],
    productoSeleccionado: null,
    opcionesSeleccionadas: [],
    usuario: null,
    tokenCsrf: "",
    enviandoPedido: false
};

const moneda = new Intl.NumberFormat("es-MX", {
    style: "currency",
    currency: "MXN"
});

const $ = id => document.getElementById(id);

document.addEventListener("DOMContentLoaded", iniciar);

async function iniciar() {
    estado.carrito = recuperarCarrito();

    configurarEventos();
    renderizarCarrito();

    await Promise.allSettled([
        cargarProductos(),
        consultarSesion()
    ]);
}

function configurarEventos() {
    $("buscador").addEventListener("input", evento => {
        estado.busqueda = evento.target.value.trim();
        $("btnLimpiarBusqueda").hidden = !estado.busqueda;
        renderizarProductos();
    });

    $("btnLimpiarBusqueda").addEventListener("click", () => {
        $("buscador").value = "";
        estado.busqueda = "";
        $("btnLimpiarBusqueda").hidden = true;
        renderizarProductos();
    });

    $("ordenProductos").addEventListener("change", evento => {
        estado.orden = evento.target.value;
        renderizarProductos();
    });

    $("btnActualizarCatalogo").addEventListener("click", cargarProductos);
    $("btnReintentar").addEventListener("click", cargarProductos);

    $("btnVerTodos").addEventListener("click", () => {
        estado.categoriaActual = "Todos";
        estado.busqueda = "";
        $("buscador").value = "";
        $("btnLimpiarBusqueda").hidden = true;
        renderizarCategorias();
        renderizarProductos();
    });

    $("btnCarrito").addEventListener("click", abrirCarrito);
    $("btnCerrarCarrito").addEventListener("click", cerrarCarrito);
    $("overlay").addEventListener("click", cerrarCarrito);

    $("btnSeguirComprando").addEventListener("click", () => {
        cerrarCarrito();
        $("catalogo").scrollIntoView({
            behavior: "smooth"
        });
    });

    $("btnVaciarCarrito").addEventListener("click", vaciarCarrito);
    $("btnConfirmarPedido").addEventListener("click", abrirPedido);

    $("btnCerrarProducto").addEventListener("click", () => {
        $("modalProducto").close();
    });

    $("btnReducirCantidad").addEventListener("click", () => {
        modificarCantidadProducto(-1);
    });

    $("btnAumentarCantidad").addEventListener("click", () => {
        modificarCantidadProducto(1);
    });

    $("cantidadProducto").addEventListener("input", actualizarTotalProducto);

    $("formProducto").addEventListener("submit", agregarProducto);

    $("btnCerrarPedido").addEventListener("click", () => {
        if (!estado.enviandoPedido) {
            $("modalPedido").close();
        }
    });

    $("modalPedido").addEventListener("cancel", evento => {
        if (estado.enviandoPedido) {
            evento.preventDefault();
        }
    });

    document.querySelectorAll(
        'input[name="tipoEntrega"]'
    ).forEach(campo => {
        campo.addEventListener("change", actualizarTipoEntrega);
    });

    $("telefonoPedido").addEventListener("input", evento => {
        evento.target.value = evento.target.value
            .replace(/[^0-9]/g, "")
            .slice(0, 10);
    });

    $("formPedido").addEventListener("submit", registrarPedido);

    $("btnCerrarConfirmacion").addEventListener("click", () => {
        $("modalConfirmacion").close();
    });

    $("btnPerfil").addEventListener("click", mostrarPerfil);

    $("btnCerrarPerfil").addEventListener("click", () => {
        $("modalPerfil").close();
    });

    $("formCerrarSesion").addEventListener("submit", cerrarSesion);

    $("btnMenuMovil").addEventListener("click", () => {
        const abierto = $("navegacion").classList.toggle("abierto");

        $("btnMenuMovil").setAttribute(
            "aria-expanded",
            String(abierto)
        );
    });

    document.addEventListener("keydown", evento => {
        if (evento.key === "Escape" && !$("carrito").hidden) {
            cerrarCarrito();
        }
    });
}

async function solicitar(url, configuracion = {}) {
    const metodo = configuracion.method || "GET";

    const encabezados = new Headers(
        configuracion.headers || {}
    );

    encabezados.set("Accept", "application/json");

    if (!["GET", "HEAD", "OPTIONS"].includes(metodo)) {
        if (estado.tokenCsrf) {
            encabezados.set(
                "X-CSRF-Token",
                estado.tokenCsrf
            );
        }
    }

    const respuesta = await fetch(url, {
        ...configuracion,
        headers: encabezados,
        credentials: "same-origin",
        cache: "no-store"
    });

    const token = respuesta.headers.get("X-CSRF-Token");

    if (token) {
        estado.tokenCsrf = token;
        $("csrfCerrarSesion").value = token;
    }

    if (respuesta.redirected) {
        const destino = new URL(respuesta.url);

        if (/\/login(?:\.jsp)?$/.test(destino.pathname)) {
            const error = new Error(
                "Debes iniciar sesión para continuar."
            );

            error.estado = 401;
            throw error;
        }
    }

    const tipo = respuesta.headers.get("Content-Type") || "";

    let datos = null;

    if (tipo.includes("application/json")) {
        datos = await respuesta.json();
    }

    if (!respuesta.ok) {
        const error = new Error(
            datos?.mensaje ||
            datos?.error ||
            mensajeHttp(respuesta.status)
        );

        error.estado = respuesta.status;
        throw error;
    }

    if (datos === null) {
        throw new Error(
            "El servidor devolvió una respuesta inesperada."
        );
    }

    if (datos.exito === false) {
        throw new Error(
            datos.mensaje || "No fue posible completar la operación."
        );
    }

    return datos;
}

function mensajeHttp(codigo) {
    const mensajes = {
        400: "Los datos enviados no son válidos.",
        401: "Debes iniciar sesión para continuar.",
        403: "No tienes permiso o la sesión de seguridad expiró.",
        404: "No se encontró la información solicitada.",
        409: "No fue posible completar la operación en el estado actual.",
        429: "Demasiadas solicitudes. Intenta más tarde.",
        500: "Ocurrió un error en el servidor.",
        503: "El servicio no está disponible temporalmente."
    };

    return mensajes[codigo] ||
        "No fue posible completar la solicitud.";
}

async function cargarProductos() {
    $("cargandoProductos").hidden = false;
    $("errorProductos").hidden = true;
    $("sinProductos").hidden = true;
    $("productos").replaceChildren();

    $("cantidadProductos").textContent =
        "Consultando productos...";

    try {
        const respuesta = await solicitar(
            `${API.productos}?accion=catalogo`
        );

        const productos = extraerLista(
            respuesta,
            "productos"
        );

        estado.productos = productos
            .map(normalizarProducto)
            .filter(producto => producto.idProducto > 0);

        obtenerCategorias();
        renderizarCategorias();
        renderizarProductos();

    } catch (error) {
        $("errorProductos").hidden = false;

        $("mensajeErrorProductos").textContent =
            error.message;

        $("cantidadProductos").textContent =
            "Catálogo no disponible";

    } finally {
        $("cargandoProductos").hidden = true;
    }
}

function extraerLista(respuesta, propiedad) {
    if (Array.isArray(respuesta)) {
        return respuesta;
    }

    if (Array.isArray(respuesta?.[propiedad])) {
        return respuesta[propiedad];
    }

    if (Array.isArray(respuesta?.datos)) {
        return respuesta.datos;
    }

    if (Array.isArray(respuesta?.datos?.[propiedad])) {
        return respuesta.datos[propiedad];
    }

    if (Array.isArray(respuesta?.data)) {
        return respuesta.data;
    }

    if (Array.isArray(respuesta?.data?.[propiedad])) {
        return respuesta.data[propiedad];
    }

    throw new Error(
        "La estructura de datos recibida no es válida."
    );
}

function normalizarProducto(producto) {
    const categoria =
        producto.nombreCategoria ||
        producto.categoria?.nombre ||
        (
            typeof producto.categoria === "string"
                ? producto.categoria
                : ""
        ) ||
        (
            producto.idCategoria
                ? `Categoría ${producto.idCategoria}`
                : "Otros"
        );

    return {
        idProducto: Number(producto.idProducto || 0),
        idCategoria: Number(producto.idCategoria || 0),
        codigo: String(producto.codigo || ""),
        nombre: String(producto.nombre || ""),
        descripcion: String(producto.descripcion || ""),
        presentacion: String(producto.presentacion || ""),
        categoria: String(categoria),
        precio: Number(producto.precio || 0),
        imagen: String(producto.imagen || ""),
        maxToppings: Math.max(
            0,
            Number(producto.maxToppings || 0)
        ),
        estado: String(producto.estado || "Disponible")
    };
}

function obtenerCategorias() {
    estado.categorias = [
        "Todos",
        ...new Set(
            estado.productos.map(producto => producto.categoria)
        )
    ];

    if (!estado.categorias.includes(estado.categoriaActual)) {
        estado.categoriaActual = "Todos";
    }
}

function renderizarCategorias() {
    const contenedor = $("categorias");

    contenedor.replaceChildren();

    estado.categorias.forEach(categoria => {
        const boton = document.createElement("button");

        boton.type = "button";
        boton.className = "categoria";
        boton.textContent = categoria;
        boton.dataset.categoria = categoria;

        const activa = categoria === estado.categoriaActual;

        boton.classList.toggle("activa", activa);

        boton.setAttribute(
            "aria-pressed",
            String(activa)
        );

        boton.addEventListener("click", () => {
            estado.categoriaActual = categoria;
            renderizarCategorias();
            renderizarProductos();
        });

        contenedor.appendChild(boton);
    });
}

function normalizarTexto(texto) {
    return String(texto || "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
}

function obtenerProductosFiltrados() {
    const busqueda = normalizarTexto(estado.busqueda);

    const productos = estado.productos.filter(producto => {
        const coincideCategoria =
            estado.categoriaActual === "Todos" ||
            producto.categoria === estado.categoriaActual;

        const texto = normalizarTexto([
            producto.nombre,
            producto.descripcion,
            producto.categoria,
            producto.presentacion
        ].join(" "));

        return coincideCategoria && texto.includes(busqueda);
    });

    switch (estado.orden) {
        case "precioAsc":
            productos.sort((a, b) => a.precio - b.precio);
            break;

        case "precioDesc":
            productos.sort((a, b) => b.precio - a.precio);
            break;

        case "nombreAsc":
            productos.sort((a, b) =>
                a.nombre.localeCompare(b.nombre, "es")
            );
            break;

        case "nombreDesc":
            productos.sort((a, b) =>
                b.nombre.localeCompare(a.nombre, "es")
            );
            break;
    }

    return productos;
}

function renderizarProductos() {
    const productos = obtenerProductosFiltrados();
    const contenedor = $("productos");

    contenedor.replaceChildren();

    $("sinProductos").hidden = productos.length !== 0;

    $("cantidadProductos").textContent =
        `${productos.length} producto(s) encontrado(s)`;

    const fragmento = document.createDocumentFragment();

    productos.forEach(producto => {
        const tarjeta = $("plantillaProducto")
            .content.cloneNode(true);

        tarjeta.querySelector(
            ".producto-nombre"
        ).textContent = producto.nombre;

        tarjeta.querySelector(
            ".producto-descripcion"
        ).textContent = producto.descripcion;

        tarjeta.querySelector(
            ".producto-presentacion"
        ).textContent = producto.presentacion;

        tarjeta.querySelector(
            ".producto-categoria"
        ).textContent = producto.categoria;

        tarjeta.querySelector(
            ".producto-precio"
        ).textContent = moneda.format(producto.precio);

        tarjeta.querySelector(
            ".estado-producto"
        ).textContent = producto.estado;

        configurarImagen(
            tarjeta.querySelector(".imagen-producto"),
            tarjeta.querySelector(".icono-producto"),
            producto
        );

        const boton = tarjeta.querySelector(".btn-agregar");

        const disponible =
            producto.estado.toLowerCase() === "disponible";

        boton.disabled = !disponible;

        boton.textContent =
            disponible ? "Agregar" : "No disponible";

        boton.addEventListener("click", () => {
            abrirProducto(producto.idProducto);
        });

        fragmento.appendChild(tarjeta);
    });

    contenedor.appendChild(fragmento);
}

function obtenerIcono(categoria) {
    const texto = normalizarTexto(categoria);

    if (texto.includes("crepa")) return "🥞";
    if (texto.includes("waffle")) return "🧇";
    if (texto.includes("bebida")) return "🥤";
    if (texto.includes("cafe")) return "☕";
    if (texto.includes("helado")) return "🍨";
    if (texto.includes("pastel")) return "🍰";
    if (texto.includes("galleta")) return "🍪";
    if (texto.includes("fresa")) return "🍓";
    if (texto.includes("chocolate")) return "🍫";

    return "🧁";
}

function configurarImagen(imagen, icono, producto) {
    imagen.hidden = true;
    imagen.removeAttribute("src");

    icono.hidden = false;
    icono.textContent = obtenerIcono(producto.categoria);

    if (!producto.imagen) {
        return;
    }

    try {
        const url = new URL(
            producto.imagen,
            document.baseURI
        );

        if (
            url.origin !== window.location.origin ||
            !["http:", "https:"].includes(url.protocol)
        ) {
            return;
        }

        imagen.alt = producto.nombre;

        imagen.onload = () => {
            imagen.hidden = false;
            icono.hidden = true;
        };

        imagen.onerror = () => {
            imagen.hidden = true;
            icono.hidden = false;
        };

        imagen.src = url.href;

    } catch {
        imagen.hidden = true;
        icono.hidden = false;
    }
}

async function abrirProducto(idProducto) {
    try {
        const respuesta = await solicitar(
            `${API.productos}?accion=detalle&idProducto=${idProducto}`
        );

        const datos =
            respuesta.datos ||
            respuesta.data ||
            respuesta;

        const productoOriginal =
            datos.producto || datos;

        const producto = normalizarProducto({
            ...estado.productos.find(
                item => item.idProducto === idProducto
            ),
            ...productoOriginal
        });

        if (
            producto.idProducto !== idProducto ||
            producto.estado.toLowerCase() !== "disponible"
        ) {
            throw new Error(
                "El producto ya no se encuentra disponible."
            );
        }

        const opcionesOriginales =
            datos.opciones ||
            respuesta.opciones ||
            productoOriginal.opciones ||
            [];

        const opciones = Array.isArray(opcionesOriginales)
            ? opcionesOriginales
            : [];

        estado.productoSeleccionado = {
            ...producto,
            opciones: opciones
                .map(normalizarOpcion)
                .filter(opcion =>
                    opcion.idOpcion > 0 && opcion.activo
                )
        };

        estado.opcionesSeleccionadas = [];

        $("formProducto").reset();
        $("cantidadProducto").value = 1;
        $("idProductoSeleccionado").value = producto.idProducto;

        $("nombreProducto").textContent = producto.nombre;
        $("descripcionProducto").textContent = producto.descripcion;
        $("presentacionProducto").textContent = producto.presentacion;

        $("precioProducto").textContent =
            moneda.format(producto.precio);

        $("errorProducto").hidden = true;

        configurarImagen(
            $("imagenProducto"),
            $("iconoProducto"),
            producto
        );

        renderizarOpciones();
        actualizarTotalProducto();

        if (!$("modalProducto").open) {
            $("modalProducto").showModal();
        }

    } catch (error) {
        notificar(error.message, "error");
    }
}

function normalizarOpcion(opcion) {
    return {
        idOpcion: Number(opcion.idOpcion || 0),
        nombre: String(opcion.nombre || ""),
        tipo: String(opcion.tipo || "").toUpperCase(),
        precioExtra: Number(opcion.precioExtra || 0),
        activo:
            opcion.activo !== false &&
            opcion.activo !== 0 &&
            opcion.activo !== "0"
    };
}

function renderizarOpciones() {
    const producto = estado.productoSeleccionado;

    const toppings = producto.opciones.filter(
        opcion => opcion.tipo === "TOPPING"
    );

    const salsas = producto.opciones.filter(
        opcion => opcion.tipo === "SALSA"
    );

    const jarabes = producto.opciones.filter(
        opcion => opcion.tipo === "JARABE"
    );

    $("seccionToppings").hidden =
        toppings.length === 0 || producto.maxToppings === 0;

    $("seccionSalsas").hidden = salsas.length === 0;
    $("seccionJarabes").hidden = jarabes.length === 0;

    $("limiteToppings").textContent =
        `Puedes seleccionar hasta ${producto.maxToppings} topping(s).`;

    renderizarGrupoOpciones(
        $("listaToppings"),
        producto.maxToppings > 0 ? toppings : [],
        "TOPPING"
    );

    renderizarGrupoOpciones(
        $("listaSalsas"),
        salsas,
        "SALSA"
    );

    renderizarGrupoOpciones(
        $("listaJarabes"),
        jarabes,
        "JARABE"
    );
}

function renderizarGrupoOpciones(contenedor, opciones, tipo) {
    contenedor.replaceChildren();

    if (tipo !== "TOPPING" && opciones.length > 0) {
        const etiqueta = document.createElement("label");
        etiqueta.className = "opcion-extra";

        const campo = document.createElement("input");

        campo.type = "radio";
        campo.name = `opcion-${tipo}`;
        campo.value = "";
        campo.checked = true;

        campo.addEventListener("change", () => {
            estado.opcionesSeleccionadas =
                estado.opcionesSeleccionadas.filter(
                    opcion => opcion.tipo !== tipo
                );

            actualizarTotalProducto();
        });

        etiqueta.append(
            campo,
            document.createTextNode(" Sin complemento")
        );

        contenedor.appendChild(etiqueta);
    }

    opciones.forEach(opcion => {
        const etiqueta = document.createElement("label");

        etiqueta.className = "opcion-extra";

        const campo = document.createElement("input");

        campo.type =
            tipo === "TOPPING" ? "checkbox" : "radio";

        campo.name = `opcion-${tipo}`;
        campo.value = opcion.idOpcion;

        const nombre = document.createElement("span");

        nombre.textContent = opcion.nombre;

        const precio = document.createElement("span");

        precio.className = "precio-extra";

        precio.textContent =
            opcion.precioExtra > 0
                ? `+ ${moneda.format(opcion.precioExtra)}`
                : "Sin costo extra";

        campo.addEventListener("change", () => {
            seleccionarOpcion(opcion, campo);
        });

        etiqueta.append(campo, nombre, precio);

        contenedor.appendChild(etiqueta);
    });
}

function seleccionarOpcion(opcion, campo) {
    $("errorProducto").hidden = true;

    if (opcion.tipo === "TOPPING") {
        const cantidad = estado.opcionesSeleccionadas.filter(
            item => item.tipo === "TOPPING"
        ).length;

        if (
            campo.checked &&
            cantidad >= estado.productoSeleccionado.maxToppings
        ) {
            campo.checked = false;

            mostrarErrorProducto(
                "Has alcanzado el límite de toppings."
            );

            return;
        }

        if (campo.checked) {
            estado.opcionesSeleccionadas.push({
                ...opcion,
                cantidad: 1
            });

        } else {
            estado.opcionesSeleccionadas =
                estado.opcionesSeleccionadas.filter(
                    item => item.idOpcion !== opcion.idOpcion
                );
        }

    } else {
        estado.opcionesSeleccionadas =
            estado.opcionesSeleccionadas.filter(
                item => item.tipo !== opcion.tipo
            );

        if (campo.checked) {
            estado.opcionesSeleccionadas.push({
                ...opcion,
                cantidad: 1
            });
        }
    }

    actualizarTotalProducto();
}

function mostrarErrorProducto(mensaje) {
    $("errorProducto").textContent = mensaje;
    $("errorProducto").hidden = false;
}

function modificarCantidadProducto(incremento) {
    const cantidad = Number($("cantidadProducto").value) || 1;

    $("cantidadProducto").value =
        Math.max(1, Math.min(99, cantidad + incremento));

    actualizarTotalProducto();
}

function calcularPrecioUnitario(producto) {
    const extras = (producto.opciones || []).reduce(
        (total, opcion) =>
            total + Number(opcion.precioExtra || 0) *
            Number(opcion.cantidad || 1),
        0
    );

    return Number(producto.precio || 0) + extras;
}

function actualizarTotalProducto() {
    if (!estado.productoSeleccionado) {
        return;
    }

    const cantidad = Math.max(
        1,
        Math.min(99, Number($("cantidadProducto").value) || 1)
    );

    const precio = calcularPrecioUnitario({
        ...estado.productoSeleccionado,
        opciones: estado.opcionesSeleccionadas
    });

    $("totalProducto").textContent =
        moneda.format(precio * cantidad);
}

function agregarProducto(evento) {
    evento.preventDefault();

    const producto = estado.productoSeleccionado;

    if (!producto) {
        return;
    }

    const cantidad = Number($("cantidadProducto").value);

    if (
        !Number.isInteger(cantidad) ||
        cantidad < 1 ||
        cantidad > 99
    ) {
        mostrarErrorProducto("La cantidad no es válida.");
        return;
    }

    const opciones = estado.opcionesSeleccionadas.map(
        opcion => ({ ...opcion })
    );

    const observaciones =
        $("observacionesProducto").value.trim().slice(0, 300);

    const clave = generarClaveProducto(
        producto.idProducto,
        opciones,
        observaciones
    );

    const existente = estado.carrito.find(
        item => item.clave === clave
    );

    if (existente) {
        if (existente.cantidad + cantidad > 99) {
            mostrarErrorProducto(
                "No puedes agregar más de 99 unidades de esta combinación."
            );

            return;
        }

        existente.cantidad += cantidad;

    } else {
        estado.carrito.push({
            clave,
            idProducto: producto.idProducto,
            nombre: producto.nombre,
            categoria: producto.categoria,
            precio: producto.precio,
            imagen: producto.imagen,
            cantidad,
            opciones,
            observaciones
        });
    }

    guardarCarrito();
    renderizarCarrito();

    $("modalProducto").close();

    notificar(
        `${producto.nombre} agregado al carrito.`,
        "exito"
    );
}

function generarClaveProducto(idProducto, opciones, observaciones) {
    const identificadores = opciones
        .map(opcion =>
            `${opcion.idOpcion}:${opcion.cantidad || 1}`
        )
        .sort()
        .join(",");

    return JSON.stringify([
        idProducto,
        identificadores,
        observaciones
    ]);
}

function recuperarCarrito() {
    try {
        const datos = JSON.parse(
            localStorage.getItem(CLAVE_CARRITO) || "[]"
        );

        if (!Array.isArray(datos)) {
            return [];
        }

        return datos.filter(item =>
            Number.isInteger(item.idProducto) &&
            item.idProducto > 0 &&
            Number.isInteger(item.cantidad) &&
            item.cantidad >= 1 &&
            item.cantidad <= 99 &&
            Number.isFinite(item.precio) &&
            item.precio >= 0 &&
            typeof item.clave === "string" &&
            Array.isArray(item.opciones)
        );

    } catch {
        return [];
    }
}

function guardarCarrito() {
    try {
        localStorage.setItem(
            CLAVE_CARRITO,
            JSON.stringify(estado.carrito)
        );

    } catch {
        notificar(
            "El carrito no pudo guardarse en este navegador.",
            "error"
        );
    }
}

function calcularSubtotal() {
    return estado.carrito.reduce(
        (total, producto) =>
            total +
            calcularPrecioUnitario(producto) *
            producto.cantidad,
        0
    );
}

function contarProductosCarrito() {
    return estado.carrito.reduce(
        (total, producto) => total + producto.cantidad,
        0
    );
}

function renderizarCarrito() {
    const contenedor = $("lista-carrito");

    contenedor.replaceChildren();

    const cantidad = contarProductosCarrito();

    $("contador").textContent = cantidad;

    $("resumenCarrito").textContent =
        `${cantidad} producto(s)`;

    $("carritoVacio").hidden = cantidad > 0;
    $("carritoResumen").hidden = cantidad === 0;

    estado.carrito.forEach(producto => {
        contenedor.appendChild(
            crearElementoCarrito(producto)
        );
    });

    const subtotal = calcularSubtotal();

    $("subtotalCarrito").textContent =
        moneda.format(subtotal);

    $("envioCarrito").textContent = "Por confirmar";

    $("total").textContent =
        moneda.format(subtotal);
}

function crearElementoCarrito(producto) {
    const articulo = document.createElement("article");

    articulo.className = "carrito-item";

    const imagen = document.createElement("div");

    imagen.className = "carrito-item-imagen";

    imagen.textContent =
        obtenerIcono(producto.categoria);

    const contenido = document.createElement("div");

    contenido.className = "carrito-item-contenido";

    const nombre = document.createElement("h3");

    nombre.textContent = producto.nombre;

    const precio = document.createElement("p");

    precio.textContent =
        `${moneda.format(calcularPrecioUnitario(producto))} por unidad`;

    contenido.append(nombre, precio);

    if (producto.opciones.length > 0) {
        const extras = document.createElement("p");

        extras.className = "carrito-extras";

        extras.textContent = producto.opciones
            .map(opcion => opcion.nombre)
            .join(", ");

        contenido.appendChild(extras);
    }

    if (producto.observaciones) {
        const observaciones = document.createElement("p");

        observaciones.className = "carrito-observaciones";

        observaciones.textContent = producto.observaciones;

        contenido.appendChild(observaciones);
    }

    const controles = document.createElement("div");

    controles.className = "selector-cantidad";

    const reducir = crearBoton("−", () => {
        cambiarCantidadCarrito(producto.clave, -1);
    });

    reducir.setAttribute("aria-label", "Reducir cantidad");

    const cantidad = document.createElement("span");

    cantidad.textContent = producto.cantidad;

    const aumentar = crearBoton("+", () => {
        cambiarCantidadCarrito(producto.clave, 1);
    });

    aumentar.setAttribute("aria-label", "Aumentar cantidad");

    controles.append(reducir, cantidad, aumentar);

    const total = document.createElement("strong");

    total.textContent = moneda.format(
        calcularPrecioUnitario(producto) *
        producto.cantidad
    );

    const eliminar = crearBoton("Eliminar", () => {
        eliminarProducto(producto.clave);
    });

    eliminar.className = "btn-eliminar";

    contenido.append(controles, total, eliminar);

    articulo.append(imagen, contenido);

    return articulo;
}

function crearBoton(texto, accion) {
    const boton = document.createElement("button");

    boton.type = "button";
    boton.textContent = texto;

    boton.addEventListener("click", accion);

    return boton;
}

function cambiarCantidadCarrito(clave, incremento) {
    const producto = estado.carrito.find(
        item => item.clave === clave
    );

    if (!producto) {
        return;
    }

    const cantidad = producto.cantidad + incremento;

    if (cantidad > 99) {
        notificar(
            "La cantidad máxima es de 99 unidades.",
            "error"
        );

        return;
    }

    if (cantidad <= 0) {
        eliminarProducto(clave);
        return;
    }

    producto.cantidad = cantidad;

    guardarCarrito();
    renderizarCarrito();
}

function eliminarProducto(clave) {
    estado.carrito = estado.carrito.filter(
        producto => producto.clave !== clave
    );

    guardarCarrito();
    renderizarCarrito();

    notificar("Producto eliminado del carrito.", "exito");
}

function vaciarCarrito() {
    if (estado.carrito.length === 0) {
        return;
    }

    if (!window.confirm("¿Deseas vaciar todo el carrito?")) {
        return;
    }

    estado.carrito = [];

    guardarCarrito();
    renderizarCarrito();

    notificar("Tu carrito está vacío.", "exito");
}

function abrirCarrito() {
    $("carrito").hidden = false;
    $("overlay").hidden = false;

    document.body.classList.add("carrito-abierto");

    $("btnCerrarCarrito").focus();
}

function cerrarCarrito() {
    $("carrito").hidden = true;
    $("overlay").hidden = true;

    document.body.classList.remove("carrito-abierto");

    $("btnCarrito").focus();
}

async function consultarSesion() {
    try {
        const respuesta = await solicitar(
            `${API.usuarios}?accion=perfil`
        );

        const datos =
            respuesta.datos ||
            respuesta.data ||
            respuesta;

        const usuario =
            datos.usuario ||
            datos.perfil ||
            datos;

        if (!Number(usuario.idUsuario)) {
            throw new Error("No existe una sesión válida.");
        }

        estado.usuario = usuario;

        $("accesoInvitado").hidden = true;
        $("accesoUsuario").hidden = false;

        $("nombreUsuario").textContent =
            usuario.nombre || "Mi cuenta";

        if (datos.tokenCsrf) {
            estado.tokenCsrf = String(datos.tokenCsrf);
        }

        $("csrfCerrarSesion").value =
            estado.tokenCsrf;

        return usuario;

    } catch (error) {
        estado.usuario = null;

        $("accesoInvitado").hidden = false;
        $("accesoUsuario").hidden = true;

        if (![401, 403].includes(error.estado)) {
            console.warn(
                "No fue posible consultar la sesión:",
                error.message
            );
        }

        return null;
    }
}

async function obtenerTokenCsrf() {
    if (estado.tokenCsrf) {
        return estado.tokenCsrf;
    }

    const respuesta = await fetch(API.login, {
        credentials: "same-origin",
        cache: "no-store",
        redirect: "follow"
    });

    const token = respuesta.headers.get("X-CSRF-Token");

    if (token) {
        estado.tokenCsrf = token;
    }

    if (!estado.tokenCsrf) {
        throw new Error(
            "No fue posible obtener el token de seguridad. Actualiza la página."
        );
    }

    $("csrfCerrarSesion").value =
        estado.tokenCsrf;

    return estado.tokenCsrf;
}

async function mostrarPerfil() {
    const usuario = await consultarSesion();

    if (!usuario) {
        window.location.href = API.login;
        return;
    }

    const contenedor = $("datosPerfil");

    contenedor.replaceChildren();

    const rol =
        usuario.rol?.nombre ||
        (
            typeof usuario.rol === "string"
                ? usuario.rol
                : ""
        );

    const campos = [
        ["Nombre", usuario.nombre],
        ["Correo electrónico", usuario.correo],
        ["Teléfono", usuario.telefono],
        ["Dirección", usuario.direccion],
        ["Colonia", usuario.colonia],
        ["Código postal", usuario.codigoPostal],
        ["Ciudad", usuario.ciudad],
        ["Tipo de cuenta", rol]
    ];

    campos.forEach(([etiqueta, valor]) => {
        const fila = document.createElement("div");

        fila.className = "perfil-fila";

        const titulo = document.createElement("strong");

        titulo.textContent = etiqueta;

        const contenido = document.createElement("p");

        contenido.textContent =
            valor || "No registrado";

        fila.append(titulo, contenido);

        contenedor.appendChild(fila);
    });

    if (!$("modalPerfil").open) {
        $("modalPerfil").showModal();
    }
}

async function cerrarSesion(evento) {
    evento.preventDefault();

    try {
        await obtenerTokenCsrf();

        $("csrfCerrarSesion").value =
            estado.tokenCsrf;

        HTMLFormElement.prototype.submit.call(
            $("formCerrarSesion")
        );

    } catch (error) {
        notificar(error.message, "error");
    }
}

async function abrirPedido() {
    if (estado.carrito.length === 0) {
        notificar("Tu carrito está vacío.", "error");
        return;
    }

    cerrarCarrito();

    $("formPedido").reset();
    $("errorPedido").hidden = true;
    $("avisoSesion").hidden = true;
    $("btnEnviarPedido").disabled = true;

    renderizarResumenPedido();
    actualizarTipoEntrega();

    if (!$("modalPedido").open) {
        $("modalPedido").showModal();
    }

    const usuario = await consultarSesion();

    if (!usuario) {
        $("avisoSesion").hidden = false;
        return;
    }

    const rol = String(
        usuario.rol?.nombre ||
        usuario.rol ||
        ""
    ).toUpperCase();

    if (rol && rol !== "CLIENTE") {
        mostrarErrorPedido(
            "Utiliza el módulo de pedidos del personal para registrar esta operación."
        );

        return;
    }

    $("telefonoPedido").value =
        usuario.telefono || "";

    $("direccionPedido").value = [
        usuario.direccion,
        usuario.colonia,
        usuario.ciudad,
        usuario.codigoPostal
    ].filter(Boolean).join(", ").slice(0, 250);

    $("referenciasPedido").value =
        usuario.referencias || "";

    $("btnEnviarPedido").disabled = false;
}

function actualizarTipoEntrega() {
    const seleccionado = document.querySelector(
        'input[name="tipoEntrega"]:checked'
    );

    const domicilio =
        seleccionado?.value === "Domicilio";

    $("datosDomicilio").hidden = !domicilio;

    $("direccionPedido").required = domicilio;
    $("direccionPedido").disabled = !domicilio;
    $("referenciasPedido").disabled = !domicilio;

    const subtotal = calcularSubtotal();

    $("subtotalPedido").textContent =
        moneda.format(subtotal);

    const costoEnvio = domicilio ? TARIFA_ENVIO_ESTIMADA : 0;

    $("costoEnvioPedido").textContent = domicilio
        ? `${moneda.format(costoEnvio)} (estimado)`
        : moneda.format(0);

    $("totalPedido").textContent = moneda.format(subtotal + costoEnvio);

    $("errorPedido").hidden = true;
}

function renderizarResumenPedido() {
    const contenedor = $("resumenProductosPedido");

    contenedor.replaceChildren();

    estado.carrito.forEach(producto => {
        const fila = document.createElement("div");

        fila.className = "resumen-fila";

        const nombre = document.createElement("span");

        nombre.textContent =
            `${producto.cantidad} × ${producto.nombre}`;

        const total = document.createElement("strong");

        total.textContent = moneda.format(
            calcularPrecioUnitario(producto) *
            producto.cantidad
        );

        fila.append(nombre, total);

        contenedor.appendChild(fila);
    });
}

function mostrarErrorPedido(mensaje) {
    $("errorPedido").textContent = mensaje;
    $("errorPedido").hidden = false;
}

async function registrarPedido(evento) {
    evento.preventDefault();

    if (estado.enviandoPedido) {
        return;
    }

    $("errorPedido").hidden = true;

    if (!estado.usuario) {
        $("avisoSesion").hidden = false;

        mostrarErrorPedido(
            "Debes iniciar sesión antes de realizar un pedido."
        );

        return;
    }

    if (estado.carrito.length === 0) {
        mostrarErrorPedido("Tu carrito está vacío.");
        return;
    }

    if (!$("formPedido").checkValidity()) {
        $("formPedido").reportValidity();
        return;
    }

    const tipoEntrega = document.querySelector(
        'input[name="tipoEntrega"]:checked'
    )?.value;

    const metodoPago = document.querySelector(
        'input[name="metodoPago"]:checked'
    )?.value;

    const telefono = $("telefonoPedido").value.trim();

    const direccion =
        $("direccionPedido").value.trim();

    if (!/^[0-9]{10}$/.test(telefono)) {
        mostrarErrorPedido(
            "Introduce un número telefónico de 10 dígitos."
        );

        return;
    }

    if (!["Recoger", "Domicilio"].includes(tipoEntrega)) {
        mostrarErrorPedido(
            "Selecciona un tipo de entrega válido."
        );

        return;
    }

    if (!["Efectivo", "Transferencia"].includes(metodoPago)) {
        mostrarErrorPedido(
            "Selecciona un método de pago válido."
        );

        return;
    }

    if (tipoEntrega === "Domicilio" && !direccion) {
        mostrarErrorPedido(
            "Introduce la dirección de entrega."
        );

        return;
    }

    const pedido = {
        tipoEntrega,
        telefono,
        direccion:
            tipoEntrega === "Domicilio"
                ? direccion
                : "",
        referencias:
            tipoEntrega === "Domicilio"
                ? $("referenciasPedido").value.trim()
                : "",
        metodoPago,
        observaciones:
            $("observacionesPedido").value.trim(),
        productos: estado.carrito.map(producto => ({
            idProducto: producto.idProducto,
            cantidad: producto.cantidad,
            observaciones: producto.observaciones || "",
            opciones: producto.opciones.map(opcion => ({
                idOpcion: opcion.idOpcion,
                cantidad: opcion.cantidad || 1
            }))
        }))
    };

    estado.enviandoPedido = true;

    $("btnEnviarPedido").disabled = true;
    $("btnCerrarPedido").disabled = true;

    $("btnEnviarPedido").textContent =
        "Registrando pedido...";

    try {
        await obtenerTokenCsrf();

        const respuesta = await solicitar(
            `${API.pedidos}?accion=registrar`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json; charset=UTF-8"
                },
                body: JSON.stringify(pedido)
            }
        );

        const resultado =
            respuesta.datos ||
            respuesta.data ||
            respuesta;

        if (!resultado.folio) {
            throw new Error(
                "No se pudo confirmar el folio. Consulta tus pedidos antes de volver a intentarlo."
            );
        }

        mostrarConfirmacion(resultado);

        estado.carrito = [];

        guardarCarrito();
        renderizarCarrito();

    } catch (error) {
        if (error.estado === 401) {
            estado.usuario = null;

            $("avisoSesion").hidden = false;

            mostrarErrorPedido(
                "Tu sesión ha expirado. Inicia sesión nuevamente."
            );

        } else if (error.estado === 403) {
            estado.tokenCsrf = "";

            mostrarErrorPedido(
                "La solicitud no pudo validarse. Actualiza la página antes de continuar."
            );

        } else if (!error.estado) {
            mostrarErrorPedido(
                `${error.message} Consulta tus pedidos antes de reenviar la solicitud.`
            );

        } else {
            mostrarErrorPedido(error.message);
        }

    } finally {
        estado.enviandoPedido = false;

        $("btnEnviarPedido").disabled =
            !estado.usuario;

        $("btnCerrarPedido").disabled = false;

        $("btnEnviarPedido").textContent =
            "Realizar pedido";
    }
}

function mostrarConfirmacion(pedido) {
    $("folioPedido").textContent =
        pedido.folio;

    $("estadoPedido").textContent =
        pedido.estado || "Pendiente";

    $("importePedidoConfirmado").textContent =
        moneda.format(Number(pedido.total || 0));

    $("linkSeguimientoPedido").href =
        `${API.pedidos}?accion=seguimiento&folio=${encodeURIComponent(pedido.folio)}`;

    $("modalPedido").close();

    if (!$("modalConfirmacion").open) {
        $("modalConfirmacion").showModal();
    }
}

let temporizadorNotificacion;

function notificar(mensaje, tipo = "exito") {
    const elemento = $("notificacion");

    clearTimeout(temporizadorNotificacion);

    elemento.textContent = mensaje;

    elemento.className =
        `notificacion notificacion-${tipo}`;

    elemento.hidden = false;

    temporizadorNotificacion = setTimeout(() => {
        elemento.hidden = true;
    }, 4000);
}