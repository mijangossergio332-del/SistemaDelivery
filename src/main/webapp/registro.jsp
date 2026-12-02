<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@page import="seguridad.CsrfFilter"%>

<%
    request.setAttribute(
        "tokenFormulario",
        CsrfFilter.obtenerOCrearToken(request)
    );
%>

<!DOCTYPE html>
<html lang="es">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <meta name="robots" content="noindex, nofollow">

    <title>Crear cuenta | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=4">

    <style>

        * {
            box-sizing: border-box;
        }

        body.registro-page {
            margin: 0;
            min-height: 100vh;
            font-family: Arial, sans-serif;
            background: linear-gradient(
                135deg,
                #fff8f2,
                #fce1e8
            );
            color: #49302b;
        }

        .registro-layout {
            min-height: 100vh;
            display: flex;
            justify-content: center;
            align-items: center;
            padding: 35px 20px;
        }

        .registro-container {
            width: 100%;
            max-width: 1150px;
            display: grid;
            grid-template-columns: 0.75fr 1.5fr;
            background: #ffffff;
            border-radius: 26px;
            overflow: hidden;
            box-shadow: 0 20px 65px rgba(73, 48, 43, 0.13);
        }

        .registro-brand {
            background: linear-gradient(
                145deg,
                #d94f70,
                #b93659
            );
            padding: 45px 30px;
            color: #ffffff;
            display: flex;
            flex-direction: column;
            justify-content: center;
            text-align: center;
        }

        .brand-icon {
            font-size: 75px;
            margin-bottom: 20px;
        }

        .registro-brand h1 {
            font-size: 38px;
            margin: 0 0 15px;
            color: #ffffff;
        }

        .registro-brand p {
            font-size: 15px;
            line-height: 1.8;
            color: #fff1f5;
        }

        .brand-divider {
            width: 65px;
            height: 3px;
            margin: 20px auto;
            border-radius: 5px;
            background: #ffffff;
        }

        .beneficios {
            margin-top: 25px;
            text-align: left;
        }

        .beneficio {
            display: flex;
            align-items: center;
            gap: 12px;
            margin-bottom: 20px;
            font-size: 14px;
            line-height: 1.5;
        }

        .beneficio-icono {
            font-size: 23px;
        }

        .registro-content {
            padding: 40px;
        }

        .back-link {
            display: inline-block;
            color: #d94f70;
            text-decoration: none;
            font-size: 14px;
            font-weight: 600;
            margin-bottom: 20px;
        }

        .back-link:hover {
            text-decoration: underline;
        }

        .registro-heading {
            margin: 0 0 10px;
            font-size: 32px;
            color: #49302b;
        }

        .registro-subtitle {
            color: #8a7670;
            font-size: 14px;
            line-height: 1.6;
            margin-bottom: 25px;
        }

        .registro-form {
            display: flex;
            flex-direction: column;
            gap: 20px;
        }

        .form-section {
            padding: 20px;
            border: 1px solid #f0e4df;
            border-radius: 14px;
            background: #fffdfc;
        }

        .section-title {
            display: flex;
            align-items: center;
            gap: 10px;
            margin: 0 0 18px;
            color: #49302b;
            font-size: 17px;
        }

        .section-number {
            width: 30px;
            height: 30px;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            border-radius: 50%;
            background: #fce1e8;
            color: #b93659;
            font-size: 13px;
            font-weight: 700;
        }

        .form-grid {
            display: grid;
            grid-template-columns: repeat(2, minmax(0, 1fr));
            gap: 16px;
        }

        .form-field {
            display: flex;
            flex-direction: column;
            gap: 7px;
            min-width: 0;
        }

        .full-width {
            grid-column: 1 / -1;
        }

        .form-field label {
            font-size: 13px;
            font-weight: 600;
            color: #49302b;
        }

        .required {
            color: #d94f70;
        }

        .form-field input,
        .form-field textarea {
            width: 100%;
            padding: 12px 13px;
            border: 1px solid #e8d9d5;
            border-radius: 9px;
            background: #ffffff;
            color: #49302b;
            font-family: inherit;
            font-size: 14px;
            outline: none;
            transition: border-color 0.2s,
                        box-shadow 0.2s;
        }

        .form-field input {
            height: 46px;
        }

        .form-field textarea {
            min-height: 85px;
            resize: vertical;
        }

        .form-field input:focus,
        .form-field textarea:focus {
            border-color: #d94f70;
            box-shadow: 0 0 0 3px rgba(217, 79, 112, 0.12);
        }

        .field-help {
            color: #8a7670;
            font-size: 11px;
            line-height: 1.5;
        }

        .password-container {
            position: relative;
        }

        .password-container input {
            padding-right: 75px;
        }

        .password-toggle {
            position: absolute;
            right: 10px;
            top: 50%;
            transform: translateY(-50%);
            border: none;
            background: transparent;
            color: #d94f70;
            font-size: 11px;
            font-weight: 600;
            cursor: pointer;
        }

        .password-strength {
            height: 7px;
            background: #f0e4df;
            border-radius: 10px;
            overflow: hidden;
            margin-top: 5px;
        }

        .strength-bar {
            height: 100%;
            width: 0;
            border-radius: 10px;
            transition: width 0.3s,
                        background 0.3s;
        }

        .strength-label {
            font-size: 12px;
            color: #8a7670;
        }

        .password-rules {
            padding: 12px;
            background: #fff5f7;
            border-radius: 9px;
            font-size: 12px;
            line-height: 1.8;
            color: #8a7670;
        }

        .password-rules strong {
            color: #49302b;
        }

        .registro-button {
            width: 100%;
            min-height: 50px;
            border: none;
            border-radius: 10px;
            background: #d94f70;
            color: #ffffff;
            font-size: 15px;
            font-weight: 700;
            cursor: pointer;
            transition: background 0.2s;
        }

        .registro-button:hover {
            background: #bd3b5c;
        }

        .registro-button:disabled {
            background: #c9b8b8;
            cursor: not-allowed;
        }

        .registro-alert {
            padding: 15px 17px;
            margin-bottom: 20px;
            border-radius: 10px;
            font-size: 13px;
            line-height: 1.7;
            overflow-wrap: anywhere;
        }

        .alert-error {
            background: #fff0f0;
            border: 1px solid #f1b9b9;
            color: #a52e36;
        }

        .alert-error ul {
            margin: 8px 0 0;
            padding-left: 20px;
        }

        .login-section {
            border-top: 1px solid #f0e4df;
            margin-top: 25px;
            padding-top: 22px;
            text-align: center;
            font-size: 14px;
            color: #8a7670;
        }

        .login-section a {
            color: #d94f70;
            text-decoration: none;
            font-weight: 700;
        }

        .login-section a:hover {
            text-decoration: underline;
        }

        .security-notice {
            text-align: center;
            font-size: 12px;
            line-height: 1.6;
            color: #8a7670;
        }

        .registro-footer {
            text-align: center;
            font-size: 11px;
            color: #a08b85;
            margin-top: 20px;
        }

        @media (max-width: 850px) {

            .registro-container {
                grid-template-columns: 1fr;
                max-width: 650px;
            }

            .registro-brand {
                padding: 30px 25px;
            }

            .registro-brand h1 {
                font-size: 30px;
            }

            .brand-icon {
                font-size: 45px;
                margin-bottom: 10px;
            }

            .beneficios {
                display: none;
            }

            .brand-divider {
                margin: 12px auto;
            }

            .registro-content {
                padding: 30px 25px;
            }
        }

        @media (max-width: 500px) {

            .form-grid {
                grid-template-columns: 1fr;
            }

            .registro-layout {
                padding: 15px 10px;
            }

            .registro-content {
                padding: 25px 18px;
            }

            .form-section {
                padding: 15px;
            }

            .registro-heading {
                font-size: 26px;
            }
        }

    </style>

</head>

<body class="registro-page">

    <main class="registro-layout">

        <section class="registro-container">

            <aside class="registro-brand">

                <div class="brand-icon" aria-hidden="true">
                    🧁
                </div>

                <h1>Dulce Placer</h1>

                <div class="brand-divider"></div>

                <p>
                    Pequeños momentos, grandes sabores.
                </p>

                <p>
                    Crea tu cuenta y disfruta una experiencia
                    llena de dulzura.
                </p>

                <div class="beneficios">

                    <div class="beneficio">

                        <span class="beneficio-icono"
                              aria-hidden="true">
                            🛒
                        </span>

                        Realiza tus pedidos en línea.

                    </div>

                    <div class="beneficio">

                        <span class="beneficio-icono"
                              aria-hidden="true">
                            🧁
                        </span>

                        Personaliza tus postres favoritos.

                    </div>

                    <div class="beneficio">

                        <span class="beneficio-icono"
                              aria-hidden="true">
                            🚚
                        </span>

                        Consulta el estado de tus pedidos.

                    </div>

                    <div class="beneficio">

                        <span class="beneficio-icono"
                              aria-hidden="true">
                            📋
                        </span>

                        Consulta tu historial de compras.

                    </div>

                    <div class="beneficio">

                        <span class="beneficio-icono"
                              aria-hidden="true">
                            🔒
                        </span>

                        Accede a tu cuenta personal.

                    </div>

                </div>

            </aside>

            <section class="registro-content">

                <a class="back-link"
                   href="${pageContext.request.contextPath}/index.html">

                    ← Volver al menú

                </a>

                <h2 class="registro-heading">

                    Crea tu cuenta

                </h2>

                <p class="registro-subtitle">

                    Completa tus datos para comenzar a realizar
                    pedidos en Dulce Placer.

                </p>

                <c:if test="${not empty requestScope.error}">

                    <div class="registro-alert alert-error"
                         role="alert">

                        <strong>
                            No fue posible completar el registro.
                        </strong>

                        <c:choose>

                            <c:when test="${not empty requestScope.errores}">

                                <ul>

                                    <c:forEach
                                        var="error"
                                        items="${requestScope.errores}">

                                        <li>
                                            <c:out value="${error}"/>
                                        </li>

                                    </c:forEach>

                                </ul>

                            </c:when>

                            <c:otherwise>

                                <p>
                                    <c:out value="${requestScope.error}"/>
                                </p>

                            </c:otherwise>

                        </c:choose>

                    </div>

                </c:if>

                <form id="formRegistro"
                      class="registro-form"
                      method="POST"
                      action="${pageContext.request.contextPath}/registro">

                    <input type="hidden"
                           name="_csrf"
                           value="${fn:escapeXml(requestScope.tokenFormulario)}">

                    <section class="form-section">

                        <h3 class="section-title">

                            <span class="section-number">
                                1
                            </span>

                            Información personal

                        </h3>

                        <div class="form-grid">

                            <div class="form-field full-width">

                                <label for="nombre">

                                    Nombre completo

                                    <span class="required">*</span>

                                </label>

                                <input type="text"
                                       id="nombre"
                                       name="nombre"
                                       value="${fn:escapeXml(requestScope.nombre)}"
                                       placeholder="Nombre y apellidos"
                                       minlength="3"
                                       maxlength="120"
                                       autocomplete="name"
                                       required>

                            </div>

                            <div class="form-field">

                                <label for="correo">

                                    Correo electrónico

                                    <span class="required">*</span>

                                </label>

                                <input type="email"
                                       id="correo"
                                       name="correo"
                                       value="${fn:escapeXml(requestScope.correo)}"
                                       placeholder="correo@ejemplo.com"
                                       maxlength="150"
                                       autocomplete="email"
                                       required>

                            </div>

                            <div class="form-field">

                                <label for="telefono">

                                    Teléfono

                                    <span class="required">*</span>

                                </label>

                                <input type="tel"
                                       id="telefono"
                                       name="telefono"
                                       value="${fn:escapeXml(requestScope.telefono)}"
                                       placeholder="2281234567"
                                       maxlength="10"
                                       minlength="10"
                                       pattern="[0-9]{10}"
                                       inputmode="numeric"
                                       autocomplete="tel-national"
                                       required>

                                <span class="field-help">

                                    Número de 10 dígitos.

                                </span>

                            </div>

                        </div>

                    </section>

                    <section class="form-section">

                        <h3 class="section-title">

                            <span class="section-number">
                                2
                            </span>

                            Domicilio de entrega

                        </h3>

                        <div class="form-grid">

                            <div class="form-field full-width">

                                <label for="direccion">

                                    Calle y número

                                    <span class="required">*</span>

                                </label>

                                <input type="text"
                                       id="direccion"
                                       name="direccion"
                                       value="${fn:escapeXml(requestScope.direccion)}"
                                       placeholder="Calle, número exterior e interior"
                                       maxlength="200"
                                       autocomplete="street-address"
                                       required>

                            </div>

                            <div class="form-field">

                                <label for="colonia">

                                    Colonia

                                    <span class="required">*</span>

                                </label>

                                <input type="text"
                                       id="colonia"
                                       name="colonia"
                                       value="${fn:escapeXml(requestScope.colonia)}"
                                       placeholder="Nombre de la colonia"
                                       maxlength="100"
                                       required>

                            </div>

                            <div class="form-field">

                                <label for="codigoPostal">

                                    Código postal

                                    <span class="required">*</span>

                                </label>

                                <input type="text"
                                       id="codigoPostal"
                                       name="codigoPostal"
                                       value="${fn:escapeXml(requestScope.codigoPostal)}"
                                       placeholder="91000"
                                       maxlength="5"
                                       minlength="5"
                                       pattern="[0-9]{5}"
                                       inputmode="numeric"
                                       autocomplete="postal-code"
                                       required>

                            </div>

                            <div class="form-field full-width">

                                <label for="ciudad">

                                    Ciudad o municipio

                                    <span class="required">*</span>

                                </label>

                                <input type="text"
                                       id="ciudad"
                                       name="ciudad"
                                       value="${fn:escapeXml(requestScope.ciudad)}"
                                       placeholder="Ciudad o municipio"
                                       maxlength="100"
                                       autocomplete="address-level2"
                                       required>

                            </div>

                            <div class="form-field full-width">

                                <label for="referencias">

                                    Referencias del domicilio

                                </label>

                                <textarea
                                    id="referencias"
                                    name="referencias"
                                    maxlength="300"
                                    placeholder="Color de la fachada, entre calles o algún punto de referencia"><c:out value="${requestScope.referencias}"/></textarea>

                                <span class="field-help">

                                    Campo opcional. Máximo 300 caracteres.

                                </span>

                            </div>

                        </div>

                    </section>

                    <section class="form-section">

                        <h3 class="section-title">

                            <span class="section-number">
                                3
                            </span>

                            Seguridad de tu cuenta

                        </h3>

                        <div class="form-grid">

                            <div class="form-field">

                                <label for="contrasena">

                                    Contraseña

                                    <span class="required">*</span>

                                </label>

                                <div class="password-container">

                                    <input type="password"
                                           id="contrasena"
                                           name="contrasena"
                                           placeholder="Crea una contraseña"
                                           minlength="8"
                                           maxlength="72"
                                           autocomplete="new-password"
                                           required>

                                    <button type="button"
                                            class="password-toggle"
                                            id="togglePassword"
                                            aria-controls="contrasena"
                                            aria-pressed="false">

                                        Mostrar

                                    </button>

                                </div>

                                <div class="password-strength">

                                    <div id="strengthBar"
                                         class="strength-bar">
                                    </div>

                                </div>

                                <span id="strengthLabel"
                                      class="strength-label"
                                      aria-live="polite">

                                    Seguridad de la contraseña

                                </span>

                            </div>

                            <div class="form-field">

                                <label for="confirmarContrasena">

                                    Confirmar contraseña

                                    <span class="required">*</span>

                                </label>

                                <div class="password-container">

                                    <input type="password"
                                           id="confirmarContrasena"
                                           name="confirmarContrasena"
                                           placeholder="Repite tu contraseña"
                                           minlength="8"
                                           maxlength="72"
                                           autocomplete="new-password"
                                           required>

                                    <button type="button"
                                            class="password-toggle"
                                            id="toggleConfirmPassword"
                                            aria-controls="confirmarContrasena"
                                            aria-pressed="false">

                                        Mostrar

                                    </button>

                                </div>

                                <span id="mensajeCoincidencia"
                                      class="field-help"
                                      aria-live="polite">

                                    Ambas contraseñas deben coincidir.

                                </span>

                            </div>

                            <div class="password-rules full-width">

                                <strong>
                                    Recomendaciones de seguridad
                                </strong>

                                <div>
                                    • Mínimo 8 caracteres.
                                </div>

                                <div>
                                    • Se recomiendan 15 caracteres o más.
                                </div>

                                <div>
                                    • Utiliza una contraseña única.
                                </div>

                                <div>
                                    • Combina letras, números y símbolos.
                                </div>

                                <div>
                                    • No utilices contraseñas comunes.
                                </div>

                            </div>

                        </div>

                    </section>

                    <p class="field-help">

                        Los campos marcados con

                        <span class="required">*</span>

                        son obligatorios.

                    </p>

                    <button type="submit"
                            id="btnRegistro"
                            class="registro-button">

                        Crear mi cuenta

                    </button>

                    <div class="security-notice">

                        🔒 Tu contraseña se almacena mediante
                        un hash de seguridad, no como texto visible.

                    </div>

                </form>

                <div class="login-section">

                    ¿Ya tienes una cuenta?

                    <a href="${pageContext.request.contextPath}/login">

                        Inicia sesión aquí

                    </a>

                </div>

                <footer class="registro-footer">

                    © Dulce Placer.
                    Todos los derechos reservados.

                </footer>

            </section>

        </section>

    </main>

    <script>

        const formulario =
                document.getElementById("formRegistro");

        const nombre =
                document.getElementById("nombre");

        const correo =
                document.getElementById("correo");

        const telefono =
                document.getElementById("telefono");

        const codigoPostal =
                document.getElementById("codigoPostal");

        const contrasena =
                document.getElementById("contrasena");

        const confirmarContrasena =
                document.getElementById("confirmarContrasena");

        const strengthBar =
                document.getElementById("strengthBar");

        const strengthLabel =
                document.getElementById("strengthLabel");

        const mensajeCoincidencia =
                document.getElementById("mensajeCoincidencia");

        const btnRegistro =
                document.getElementById("btnRegistro");

        function configurarVisibilidad(
                idBoton,
                campo) {

            const boton =
                    document.getElementById(idBoton);

            boton.addEventListener("click", function () {

                const mostrar =
                        campo.type === "password";

                campo.type =
                        mostrar ? "text" : "password";

                boton.textContent =
                        mostrar ? "Ocultar" : "Mostrar";

                boton.setAttribute(
                        "aria-pressed",
                        String(mostrar)
                );

            });

        }

        configurarVisibilidad(
                "togglePassword",
                contrasena
        );

        configurarVisibilidad(
                "toggleConfirmPassword",
                confirmarContrasena
        );

        function limitarNumeros(campo, longitud) {

            campo.value =
                    campo.value
                    .replace(/[^0-9]/g, "")
                    .slice(0, longitud);

        }

        telefono.addEventListener("input", function () {

            limitarNumeros(telefono, 10);

        });

        codigoPostal.addEventListener("input", function () {

            limitarNumeros(codigoPostal, 5);

        });

        function evaluarContrasena() {

            const valor = contrasena.value;

            let puntos = 0;

            if (valor.length >= 8) {
                puntos++;
            }

            if (valor.length >= 12) {
                puntos++;
            }

            if (valor.length >= 15) {
                puntos++;
            }

            if (/[A-Z]/.test(valor) &&
                    /[a-z]/.test(valor)) {

                puntos++;
            }

            if (/[0-9]/.test(valor)) {
                puntos++;
            }

            if (/[^A-Za-z0-9\s]/.test(valor)) {
                puntos++;
            }

            if (valor.length === 0) {

                strengthBar.style.width = "0%";

                strengthLabel.textContent =
                        "Seguridad de la contraseña";

                strengthLabel.style.color =
                        "#8a7670";

                return;

            }

            if (valor.length < 8 || puntos <= 2) {

                strengthBar.style.width = "25%";

                strengthBar.style.background =
                        "#dc3545";

                strengthLabel.textContent =
                        "Complejidad baja";

                strengthLabel.style.color =
                        "#dc3545";

            } else if (puntos <= 4) {

                strengthBar.style.width = "60%";

                strengthBar.style.background =
                        "#e5a329";

                strengthLabel.textContent =
                        "Complejidad media";

                strengthLabel.style.color =
                        "#a87517";

            } else {

                strengthBar.style.width = "100%";

                strengthBar.style.background =
                        "#299764";

                strengthLabel.textContent =
                        "Complejidad alta";

                strengthLabel.style.color =
                        "#299764";

            }

        }

        function validarCoincidencia() {

            if (confirmarContrasena.value === "") {

                mensajeCoincidencia.textContent =
                        "Ambas contraseñas deben coincidir.";

                mensajeCoincidencia.style.color =
                        "#8a7670";

                confirmarContrasena.setCustomValidity("");

                return false;

            }

            const coinciden =
                    contrasena.value ===
                    confirmarContrasena.value;

            if (coinciden) {

                mensajeCoincidencia.textContent =
                        "Las contraseñas coinciden.";

                mensajeCoincidencia.style.color =
                        "#299764";

                confirmarContrasena.setCustomValidity("");

            } else {

                mensajeCoincidencia.textContent =
                        "Las contraseñas no coinciden.";

                mensajeCoincidencia.style.color =
                        "#dc3545";

                confirmarContrasena.setCustomValidity(
                        "Las contraseñas no coinciden."
                );

            }

            return coinciden;

        }

        contrasena.addEventListener("input", function () {

            contrasena.setCustomValidity("");

            evaluarContrasena();

            validarCoincidencia();

        });

        confirmarContrasena.addEventListener(
                "input",
                validarCoincidencia
        );

        formulario.addEventListener(
                "submit",
                function (evento) {

            nombre.value =
                    nombre.value.trim();

            correo.value =
                    correo.value.trim().toLowerCase();

            const camposTexto = [
                "direccion",
                "colonia",
                "ciudad",
                "referencias"
            ];

            camposTexto.forEach(function (id) {

                const campo =
                        document.getElementById(id);

                campo.value =
                        campo.value.trim();

            });

            const longitudBytes =
                    new TextEncoder()
                    .encode(contrasena.value).length;

            if (longitudBytes > 72) {

                evento.preventDefault();

                contrasena.setCustomValidity(
                        "La contraseña no puede superar los 72 bytes."
                );

                contrasena.reportValidity();

                return;

            }

            if (!validarCoincidencia()) {

                evento.preventDefault();

                confirmarContrasena.reportValidity();

                return;

            }

            if (!formulario.checkValidity()) {

                evento.preventDefault();

                formulario.reportValidity();

                return;

            }

            btnRegistro.disabled = true;

            btnRegistro.textContent =
                    "Creando tu cuenta...";

        });

        window.addEventListener("pageshow", function () {

            btnRegistro.disabled = false;

            btnRegistro.textContent =
                    "Crear mi cuenta";

        });

    </script>

</body>

</html>