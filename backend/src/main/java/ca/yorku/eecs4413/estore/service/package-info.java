/**
 * SERVICE layer: business logic, one service per component (identity, catalog, cart,
 * ordering, admin).
 *
 * <p>Rules: called by controllers; calls DAO interfaces. Knows nothing about HTTP
 * (no request/response objects, no status codes) and contains no SQL. Signals problems by
 * throwing exceptions such as {@link ca.yorku.eecs4413.estore.service.NotFoundException},
 * which the controller layer turns into HTTP responses.
 */
package ca.yorku.eecs4413.estore.service;
