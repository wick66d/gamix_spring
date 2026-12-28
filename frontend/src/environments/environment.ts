export const environment = {
  // proxy.conf.json sends /api to the Spring Boot app on port 8080, so no CORS setup is needed
  apiUrl: '/api',
  login: {
    // the realm and the client from docker/keycloak/gamix-realm.json
    authority: 'http://localhost:8085/realms/gamix',
    clientId: 'gamix-angular',
  },
};
