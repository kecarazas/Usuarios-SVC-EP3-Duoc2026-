import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "GET /api/usuarios retorna la lista de usuarios"

    request {
        method GET()
        url '/api/usuarios'
    }

    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body([
            [
                id    : 1,
                nombre: "Ana",
                rol   : "admin",
                email : "ana@example.com"
            ]
        ])
    }
}
