/**
 * CONTROLLER layer (the "C" in MVC, and the API gateway between the React views and the
 * backend). Each class maps HTTP requests under {@code /api} to service calls.
 *
 * <p>Rules: validate input, call one service, and return JSON. No business logic and no
 * SQL. Never call a DAO directly. Request and response shapes live in {@code controller.dto},
 * so a domain object containing secrets (such as a password hash) is never sent to the client.
 */
package ca.yorku.eecs4413.estore.controller;
