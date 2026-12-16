# 🍔 GlorIA Order

Aplicación web inteligente para la gestión de pedidos de La Gloriosa Hamburguesería de Bucaramanga, desarrollada con Spring Boot, PostgreSQL e inteligencia artificial mediante Gemini.

## 🎯 Objetivo

Automatizar la recepción de pedidos, reducir los tiempos de espera y ofrecer recomendaciones personalizadas según los gustos y el presupuesto del cliente.

## 🛠️ Tecnologías

- **Frontend:** HTML, CSS y JavaScript.
- **Backend:** Java 17 y Spring Boot.
- **Base de datos:** PostgreSQL 18 y pgvector.
- **Inteligencia artificial:** Gemini API.
- **Conexión a la base de datos:** JDBC.

## ⚙️ Funcionalidades

- Menú digital interactivo.
- Personalización de productos.
- Carrito de compras y cálculo automático de precios.
- Pedidos a domicilio y para recoger.
- Panel administrativo y seguimiento de pedidos.
- Asistente virtual con recomendaciones personalizadas.

## 🤖 Inteligencia artificial

Implementación de la técnica RAG mediante embeddings de 768 dimensiones y búsquedas vectoriales con pgvector, utilizando la distancia coseno para encontrar productos similares a las solicitudes del cliente.

## 📁 Estructura del proyecto

- `backend/` — API REST y lógica del negocio.
- `frontend/` — Interfaz de usuario.
- `database/` — Script SQL de la base de datos.

## 🚀 Instalación

1. Clonar el repositorio.
2. Instalar Java 17, PostgreSQL 18 y pgvector.
3. Crear la base de datos `gloriosa_order` e importar `database/gloriosa_order.sql`.
4. Abrir el backend en IntelliJ IDEA.
5. Configurar las variables de entorno `GEMINI_API_KEY`, `DB_PASSWORD` y `ADMIN_CLAVE`.
6. Ejecutar `Gloriosa.java`.

El proyecto utiliza PostgreSQL en el puerto 5433.

## 🌐 Acceso

- Cliente: http://localhost:8080
- Administrador: http://localhost:8080/admin.html

## 👩‍💻 Autores

- Vanessa Díaz
- Tomás Zorro
