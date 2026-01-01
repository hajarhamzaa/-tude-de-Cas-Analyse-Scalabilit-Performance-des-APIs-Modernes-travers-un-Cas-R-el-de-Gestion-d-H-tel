import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('errors');

// Test configuration
export const options = {
  stages: [
    { duration: '2m', target: 10 },   // Ramp up to 10 users
    { duration: '5m', target: 10 },   // Stay at 10 users
    { duration: '2m', target: 50 },   // Ramp up to 50 users
    { duration: '5m', target: 50 },   // Stay at 50 users
    { duration: '2m', target: 100 },  // Ramp up to 100 users
    { duration: '5m', target: 100 },  // Stay at 100 users
    { duration: '2m', target: 200 },  // Ramp up to 200 users
    { duration: '5m', target: 200 },  // Stay at 200 users
    { duration: '2m', target: 0 },    // Ramp down to 0 users
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'], // 95% of requests must complete below 500ms
    http_req_failed: ['rate<0.1'],    // Error rate must be less than 10%
    errors: ['rate<0.1'],             // Custom error rate must be less than 10%
  },
};

const BASE_URLS = {
  REST: 'http://localhost:8080/api',
  SOAP: 'http://localhost:8081/ws/hotel',
  GRAPHQL: 'http://localhost:4000/graphql',
};

// Test data
const testClient = {
  nom: 'Dupont',
  prenom: 'Jean',
  email: `jean.dupont.${Date.now()}@test.com`,
  telephone: '0123456789'
};

const testReservation = {
  clientId: 1,
  chambreId: 1,
  dateDebut: '2023-12-25',
  dateFin: '2023-12-27',
  preferences: 'Lit king size',
  nombrePersonnes: 2
};

// REST API Tests
export function restTests() {
  // Test POST /clients
  const createClientResponse = http.post(`${BASE_URLS.REST}/clients`, JSON.stringify(testClient), {
    headers: { 'Content-Type': 'application/json' },
  });
  
  const createClientSuccess = check(createClientResponse, {
    'POST /clients status is 201': (r) => r.status === 201,
    'POST /clients response time < 500ms': (r) => r.timings.duration < 500,
  });
  
  errorRate.add(!createClientSuccess);

  // Test GET /clients/1
  const getClientResponse = http.get(`${BASE_URLS.REST}/clients/1`);
  
  const getClientSuccess = check(getClientResponse, {
    'GET /clients/1 status is 200': (r) => r.status === 200,
    'GET /clients/1 response time < 200ms': (r) => r.timings.duration < 200,
  });
  
  errorRate.add(!getClientSuccess);

  // Test POST /reservations
  const createReservationResponse = http.post(`${BASE_URLS.REST}/reservations`, JSON.stringify(testReservation), {
    headers: { 'Content-Type': 'application/json' },
  });
  
  const createReservationSuccess = check(createReservationResponse, {
    'POST /reservations status is 201': (r) => r.status === 201,
    'POST /reservations response time < 500ms': (r) => r.timings.duration < 500,
  });
  
  errorRate.add(!createReservationSuccess);

  // Test GET /reservations/1
  const getReservationResponse = http.get(`${BASE_URLS.REST}/reservations/1`);
  
  const getReservationSuccess = check(getReservationResponse, {
    'GET /reservations/1 status is 200': (r) => r.status === 200,
    'GET /reservations/1 response time < 200ms': (r) => r.timings.duration < 200,
  });
  
  errorRate.add(!getReservationSuccess);

  sleep(1);
}

// GraphQL API Tests
export function graphqlTests() {
  const headers = { 'Content-Type': 'application/json' };
  
  // Test Create Client Mutation
  const createClientQuery = {
    query: `
      mutation {
        creerClient(
          nom: "${testClient.nom}"
          prenom: "${testClient.prenom}"
          email: "${testClient.email}"
          telephone: "${testClient.telephone}"
        ) {
          id
          nom
          prenom
          email
          telephone
        }
      }
    `
  };

  const createClientResponse = http.post(`${BASE_URLS.GRAPHQL}`, JSON.stringify(createClientQuery), { headers });
  
  const createClientSuccess = check(createClientResponse, {
    'GraphQL createClient status is 200': (r) => r.status === 200,
    'GraphQL createClient response time < 500ms': (r) => r.timings.duration < 500,
    'GraphQL createClient has data': (r) => JSON.parse(r.body).data !== undefined,
  });
  
  errorRate.add(!createClientSuccess);

  // Test Get Client Query
  const getClientQuery = {
    query: `
      {
        client(id: 1) {
          id
          nom
          prenom
          email
          telephone
        }
      }
    `
  };

  const getClientResponse = http.post(`${BASE_URLS.GRAPHQL}`, JSON.stringify(getClientQuery), { headers });
  
  const getClientSuccess = check(getClientResponse, {
    'GraphQL getClient status is 200': (r) => r.status === 200,
    'GraphQL getClient response time < 200ms': (r) => r.timings.duration < 200,
    'GraphQL getClient has data': (r) => JSON.parse(r.body).data !== undefined,
  });
  
  errorRate.add(!getClientSuccess);

  // Test Create Reservation Mutation
  const createReservationQuery = {
    query: `
      mutation {
        creerReservation(
          clientId: ${testReservation.clientId}
          chambreId: ${testReservation.chambreId}
          dateDebut: "${testReservation.dateDebut}"
          dateFin: "${testReservation.dateFin}"
          preferences: "${testReservation.preferences}"
          nombrePersonnes: ${testReservation.nombrePersonnes}
        ) {
          id
          client {
            id
            nom
          }
          chambre {
            id
            type
          }
          dateDebut
          dateFin
          prixTotal
        }
      }
    `
  };

  const createReservationResponse = http.post(`${BASE_URLS.GRAPHQL}`, JSON.stringify(createReservationQuery), { headers });
  
  const createReservationSuccess = check(createReservationResponse, {
    'GraphQL createReservation status is 200': (r) => r.status === 200,
    'GraphQL createReservation response time < 500ms': (r) => r.timings.duration < 500,
    'GraphQL createReservation has data': (r) => JSON.parse(r.body).data !== undefined,
  });
  
  errorRate.add(!createReservationSuccess);

  sleep(1);
}

// SOAP API Tests
export function soapTests() {
  const soapHeaders = { 'Content-Type': 'text/xml; charset=utf-8' };
  
  // Test Create Client
  const createClientSoap = `
    <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:hot="http://hotel.com/soap">
      <soapenv:Header/>
      <soapenv:Body>
        <hot:CreerClientRequest>
          <hot:client>
            <hot:nom>${testClient.nom}</hot:nom>
            <hot:prenom>${testClient.prenom}</hot:prenom>
            <hot:email>${testClient.email}</hot:email>
            <hot:telephone>${testClient.telephone}</hot:telephone>
          </hot:client>
        </hot:CreerClientRequest>
      </soapenv:Body>
    </soapenv:Envelope>
  `;

  const createClientResponse = http.post(`${BASE_URLS.SOAP}`, createClientSoap, { headers: soapHeaders });
  
  const createClientSuccess = check(createClientResponse, {
    'SOAP createClient status is 200': (r) => r.status === 200,
    'SOAP createClient response time < 500ms': (r) => r.timings.duration < 500,
    'SOAP createClient contains response': (r) => r.body.includes('ClientResponse'),
  });
  
  errorRate.add(!createClientSuccess);

  // Test Get Client
  const getClientSoap = `
    <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:hot="http://hotel.com/soap">
      <soapenv:Header/>
      <soapenv:Body>
        <hot:ConsulterClientRequest>
          <hot:id>1</hot:id>
        </hot:ConsulterClientRequest>
      </soapenv:Body>
    </soapenv:Envelope>
  `;

  const getClientResponse = http.post(`${BASE_URLS.SOAP}`, getClientSoap, { headers: soapHeaders });
  
  const getClientSuccess = check(getClientResponse, {
    'SOAP getClient status is 200': (r) => r.status === 200,
    'SOAP getClient response time < 200ms': (r) => r.timings.duration < 200,
    'SOAP getClient contains response': (r) => r.body.includes('ClientResponse'),
  });
  
  errorRate.add(!getClientSuccess);

  sleep(1);
}

// Main test function
export default function () {
  // Run tests for different APIs based on environment variable
  const apiType = __ENV.API_TYPE || 'REST';
  
  switch (apiType.toUpperCase()) {
    case 'REST':
      restTests();
      break;
    case 'GRAPHQL':
      graphqlTests();
      break;
    case 'SOAP':
      soapTests();
      break;
    default:
      // Run all tests if no specific API type is specified
      restTests();
      graphqlTests();
      soapTests();
      break;
  }
}

// Setup function
export function setup() {
  console.log(`Starting performance test for API: ${__ENV.API_TYPE || 'ALL'}`);
}

// Teardown function
export function teardown(data) {
  console.log('Performance test completed');
}
