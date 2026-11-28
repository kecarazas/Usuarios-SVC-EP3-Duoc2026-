import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "GET /api/usuarios/{id} responde 404 cuando el usuario no existe"

    request {
        method GET()
        url '/api/usuarios/999'
    }

    response {
        status NOT_FOUND()
    }
}
