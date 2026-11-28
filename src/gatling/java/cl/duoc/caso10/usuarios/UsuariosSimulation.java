package cl.duoc.caso10.usuarios;

import static io.gatling.javaapi.core.CoreDsl.atOnceUsers;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.jsonPath;
import static io.gatling.javaapi.core.CoreDsl.rampUsers;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

/**
 * Prueba de carga (Gatling) del microservicio Usuarios.
 *
 * <p>Requiere la aplicación en ejecución en http://localhost:8080. Uso:
 *
 * <pre>
 *   mvn -Pcarga gatling:test
 * </pre>
 *
 * <p>El reporte HTML queda en target/gatling/. La simulación falla si algún request
 * responde distinto de lo esperado o si el percentil 95 supera 1 segundo.
 */
public class UsuariosSimulation extends Simulation {

    private final HttpProtocolBuilder httpProtocol = http.baseUrl("http://localhost:8080")
        .acceptHeader("application/json")
        .contentTypeHeader("application/json");

    private final ScenarioBuilder escenario = scenario("ciclo de usuario")
        .exec(http("GET /actuator/health").get("/actuator/health").check(status().is(200)))
        .pause(1)
        .exec(http("GET /api/usuarios").get("/api/usuarios").check(status().is(200)))
        .pause(1)
        .exec(http("POST /api/usuarios")
            .post("/api/usuarios")
            .body(StringBody("{\"nombre\":\"carga\",\"rol\":\"test\",\"email\":\"carga@example.com\"}"))
            .check(status().is(201))
            .check(jsonPath("$.id").saveAs("usuarioId")))
        .pause(1)
        .exec(http("GET /api/usuarios/{id}").get("/api/usuarios/#{usuarioId}").check(status().is(200)))
        .exec(http("DELETE /api/usuarios/{id}").delete("/api/usuarios/#{usuarioId}").check(status().is(204)));

    public UsuariosSimulation() {
        super();
        setUp(escenario.injectOpen(atOnceUsers(10), rampUsers(20).during(10)))
            .protocols(httpProtocol)
            .assertions(global().failedRequests().count().is(0L), global().responseTime().percentile(95).lt(1000));
    }
}
