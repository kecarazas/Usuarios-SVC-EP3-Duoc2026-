import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "POST /api/usuarios crea un usuario y retorna 201 con su id"

    request {
        method POST()
        url '/api/usuarios'
        headers {
            contentType applicationJson()
        }
        body([
            nombre: "Ana",
            rol   : "admin",
            email : "ana@example.com"
        ])
    }

    response {
        status CREATED()
        headers {
            contentType applicationJson()
        }
        body([
            id    : $(producer(anyPositiveInt()), consumer(1)),
            nombre: "Ana",
            rol   : "admin",
            email : "ana@example.com"
        ])
    }
}
