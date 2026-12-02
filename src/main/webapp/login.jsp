<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@page import="seguridad.CsrfFilter"%>

<%
    request.setAttribute(
        "tokenFormulario",
        CsrfFilter.obtenerOCrearToken(request)
    );

    request.setAttribute(
        "nombreCampoCsrf",
        "_csrf"
    );
%>

<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <meta name="robots" content="noindex, nofollow">

    <title>Iniciar sesión | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=4">

    <style>
        * {
            box-sizing: border-box;
        }

        body.login-page {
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

        .login-layout {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 30px 20px;
        }

        .login-container {
            width: 100%;
            max-width: 950px;
            display: grid;
            grid-template-columns: 0.9fr 1.1fr;
            background: #ffffff;
            border-radius: 26px;
            overflow: hidden;
            box-shadow: 0 20px 65px rgba(73, 48, 43, 0.13);
        }

        .login-brand {
            background: linear-gradient(
                145deg,
                #d94f70,
                #b93659
            );
            color: #ffffff;
            padding: 55px 38px;
            display: flex;
            flex-direction: column;
            justify-content: center;
            text-align: center;
        }

        .brand-icon {
            font-size: 75px;
            margin-bottom: 20px;
        }

        .login-brand h1 {
            font-size: 42px;
            margin: 0 0 15px;
            color: #ffffff;
        }

        .login-brand p {
            font-size: 16px;
            line-height: 1.8;
            color: #fff1f5;
        }

        .brand-divider {
            width: 65px;
            height: 3px;
            background: #ffffff;
            margin: 20px auto;
            border-radius: 5px;
        }

        .brand-footer {
            margin-top: 35px;
            font-size: 13px;
            opacity: 0.85;
        }

        .login-content {
            padding: 45px;
        }

        .back-link {
            display: inline-block;
            color: #d94f70;
            text-decoration: none;
            font-size: 14px;
            font-weight: 600;
            margin-bottom: 30px;
        }

        .back-link:hover {
            text-decoration: underline;
        }

        .login-heading {
            margin: 0 0 10px;
            font-size: 32px;
            color: #49302b;
        }

        .login-subtitle {
            margin: 0 0 28px;
            color: #8a7670;
            font-size: 14px;
            line-height: 1.6;
        }

        .login-form {
            display: flex;
            flex-direction: column;
            gap: 20px;
        }

        .login-field {
            display: flex;
            flex-direction: column;
            gap: 8px;
        }

        .login-field label {
            font-size: 14px;
            font-weight: 600;
            color: #49302b;
        }

        .login-field input {
            width: 100%;
            height: 49px;
            padding: 12px 15px;
            border: 1px solid #e8d9d5;
            border-radius: 10px;
            background: #fffdfc;
            font-size: 14px;
            color: #49302b;
            outline: none;
            transition: border-color 0.2s,
                        box-shadow 0.2s;
        }

        .login-field input:focus {
            border-color: #d94f70;
            box-shadow: 0 0 0 3px rgba(217, 79, 112, 0.12);
        }

        .password-container {
            position: relative;
        }

        .password-container input {
            padding-right: 85px;
        }

        .password-toggle {
            position: absolute;
            right: 12px;
            top: 50%;
            transform: translateY(-50%);
            border: none;
            background: transparent;
            color: #d94f70;
            font-size: 12px;
            font-weight: 600;
            cursor: pointer;
        }

        .login-button {
            width: 100%;
            min-height: 50px;
            border: none;
            border-radius: 10px;
            background: #d94f70;
            color: #ffffff;
            font-size: 15px;
            font-weight: 700;
            cursor: pointer;
            transition: background 0.2s,
                        transform 0.2s;
        }

        .login-button:hover {
            background: #bd3b5c;
            transform: translateY(-1px);
        }

        .login-button:disabled {
            background: #c9b8b8;
            cursor: not-allowed;
            transform: none;
        }

        .login-alert {
            padding: 14px 16px;
            border-radius: 10px;
            margin-bottom: 20px;
            font-size: 13px;
            line-height: 1.6;
            overflow-wrap: anywhere;
        }

        .alert-error {
            background: #fff0f0;
            border: 1px solid #f1b9b9;
            color: #a52e36;
        }

        .alert-success {
            background: #edf8ef;
            border: 1px solid #b5dec0;
            color: #287642;
        }

        .alert-warning {
            background: #fff7e6;
            border: 1px solid #ead5a3;
            color: #90651b;
        }

        .attempt-counter {
            font-size: 13px;
            margin-top: 8px;
            font-weight: 600;
        }

        .register-section {
            border-top: 1px solid #f0e4df;
            margin-top: 28px;
            padding-top: 24px;
            text-align: center;
            font-size: 14px;
            color: #8a7670;
        }

        .register-section a {
            color: #d94f70;
            font-weight: 700;
            text-decoration: none;
        }

        .register-section a:hover {
            text-decoration: underline;
        }

        .security-notice {
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 7px;
            margin-top: 25px;
            font-size: 12px;
            color: #8a7670;
            text-align: center;
        }

        .login-footer {
            text-align: center;
            font-size: 11px;
            color: #a08b85;
            margin-top: 20px;
        }

        @media (max-width: 760px) {
            .login-container {
                grid-template-columns: 1fr;
                max-width: 500px;
            }

            .login-brand {
                padding: 30px 25px;
            }

            .brand-icon {
                font-size: 45px;
                margin-bottom: 10px;
            }

            .login-brand h1 {
                font-size: 30px;
            }

            .login-brand p {
                font-size: 13px;
                margin: 8px 0;
            }

            .brand-divider {
                margin: 12px auto;
            }

            .brand-footer {
                display: none;
            }

            .login-content {
                padding: 30px 25px;
            }

            .login-heading {
                font-size: 27px;
            }

            .back-link {
                margin-bottom: 22px;
            }
        }
    </style>
</head>

<body class="login-page">

    <main class="login-layout">

        <section class="login-container">

            <aside class="login-brand">

                <div class="brand-icon" aria-hidden="true">
                    🧁
                </div>

                <h1>Dulce Placer</h1>

                <div class="brand-divider"></div>

                <p>
                    Pequeños momentos, grandes sabores.
                </p>

                <p>
                    Disfruta tus postres favoritos,
                    realiza tus pedidos y vive una
                    experiencia llena de dulzura.
                </p>

                <div class="brand-footer">
                    Sistema de Gestión de Pedidos
                    y Ventas en Línea
                </div>

            </aside>

            <section class="login-content">

                <a class="back-link"
                   href="${pageContext.request.contextPath}/index.html">

                    ← Volver al menú

                </a>

                <h2 class="login-heading">
                    ¡Bienvenido!
                </h2>

                <p class="login-subtitle">
                    Inicia sesión para acceder a tu cuenta
                    y disfrutar de todos nuestros servicios.
                </p>

                <c:if test="${not empty requestScope.mensaje}">

                    <div class="login-alert alert-success"
                         role="status">

                        <c:out value="${requestScope.mensaje}"/>

                    </div>

                </c:if>

                <c:if test="${empty requestScope.mensaje
                              and param.registro eq '1'}">

                    <div class="login-alert alert-success"
                         role="status">

                        Tu cuenta se ha registrado correctamente.
                        Ya puedes iniciar sesión.

                    </div>

                </c:if>

                <c:if test="${empty requestScope.mensaje
                              and param.sesionCerrada eq '1'}">

                    <div class="login-alert alert-success"
                         role="status">

                        Has cerrado sesión correctamente.

                    </div>

                </c:if>

                <c:if test="${empty requestScope.mensaje
                              and param.sesionExpirada eq '1'}">

                    <div class="login-alert alert-warning"
                         role="alert">

                        Tu sesión ha expirado.
                        Inicia sesión nuevamente.

                    </div>

                </c:if>

                <c:if test="${empty requestScope.mensaje
                              and param.sesionRequerida eq '1'}">

                    <div class="login-alert alert-warning"
                         role="alert">

                        Debes iniciar sesión para continuar.

                    </div>

                </c:if>

                <c:if test="${not empty requestScope.error}">

                    <div class="login-alert alert-error"
                         role="alert">

                        <c:out value="${requestScope.error}"/>

                        <c:if test="${not empty requestScope.intentosRestantes
                                      and not requestScope.cuentaBloqueada}">

                            <div class="attempt-counter">

                                Intentos restantes:

                                <c:out value="${requestScope.intentosRestantes}"/>

                            </div>

                        </c:if>

                    </div>

                </c:if>

                <c:if test="${requestScope.cuentaBloqueada}">

                    <div class="login-alert alert-warning"
                         role="alert">

                        <strong>
                            Acceso temporalmente limitado
                        </strong>

                        <p>
                            Por seguridad, espera aproximadamente

                            <c:out value="${requestScope.minutosBloqueo}"/>

                            minutos antes de volver a intentarlo.
                        </p>

                    </div>

                </c:if>

                <form class="login-form"
                      id="formLogin"
                      method="POST"
                      action="${pageContext.request.contextPath}/login">

                    <input type="hidden"
                           name="${fn:escapeXml(requestScope.nombreCampoCsrf)}"
                           value="${fn:escapeXml(requestScope.tokenFormulario)}">

                    <div class="login-field">

                        <label for="correo">
                            Correo electrónico
                        </label>

                        <input type="email"
                               id="correo"
                               name="correo"
                               placeholder="correo@ejemplo.com"
                               value="${fn:escapeXml(requestScope.correo)}"
                               maxlength="150"
                               autocomplete="username"
                               required>

                    </div>

                    <div class="login-field">

                        <label for="contrasena">
                            Contraseña
                        </label>

                        <div class="password-container">

                            <input type="password"
                                   id="contrasena"
                                   name="contrasena"
                                   placeholder="Introduce tu contraseña"
                                   autocomplete="current-password"
                                   maxlength="72"
                                   required>

                            <button type="button"
                                    class="password-toggle"
                                    id="togglePassword"
                                    aria-controls="contrasena"
                                    aria-pressed="false">

                                Mostrar

                            </button>

                        </div>

                    </div>

                    <button type="submit"
                            class="login-button"
                            id="btnLogin">

                        Iniciar sesión

                    </button>

                </form>

                <div class="register-section">

                    ¿Todavía no tienes una cuenta?

                    <a href="${pageContext.request.contextPath}/registro">

                        Regístrate aquí

                    </a>

                </div>

                <div class="security-notice">

                    <span aria-hidden="true">🔒</span>

                    <span>
                        Acceso protegido mediante autenticación.
                    </span>

                </div>

                <footer class="login-footer">

                    © Dulce Placer.
                    Todos los derechos reservados.

                </footer>

            </section>

        </section>

    </main>

    <script>
        const campoContrasena =
                document.getElementById("contrasena");

        const botonMostrar =
                document.getElementById("togglePassword");

        const formulario =
                document.getElementById("formLogin");

        const botonLogin =
                document.getElementById("btnLogin");

        botonMostrar.addEventListener("click", function () {

            const mostrar =
                    campoContrasena.type === "password";

            campoContrasena.type =
                    mostrar ? "text" : "password";

            botonMostrar.textContent =
                    mostrar ? "Ocultar" : "Mostrar";

            botonMostrar.setAttribute(
                    "aria-pressed",
                    String(mostrar)
            );

        });

        formulario.addEventListener("submit", function (evento) {

            const correo =
                    document.getElementById("correo");

            correo.value =
                    correo.value.trim().toLowerCase();

            const longitudBytes =
                    new TextEncoder()
                    .encode(campoContrasena.value).length;

            if (longitudBytes > 72) {

                evento.preventDefault();

                campoContrasena.setCustomValidity(
                        "La contraseña no puede superar los 72 bytes."
                );

                campoContrasena.reportValidity();

                return;
            }

            if (!formulario.checkValidity()) {

                evento.preventDefault();

                formulario.reportValidity();

                return;
            }

            botonLogin.disabled = true;

            botonLogin.textContent =
                    "Iniciando sesión...";

        });

        campoContrasena.addEventListener("input", function () {

            campoContrasena.setCustomValidity("");

        });

        window.addEventListener("pageshow", function () {

            botonLogin.disabled = false;

            botonLogin.textContent =
                    "Iniciar sesión";

        });
    </script>

</body>
</html>