import React from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from 'react-query';
import { ApolloProvider, ApolloClient, InMemoryCache, createHttpLink, split } from '@apollo/client';
import { getMainDefinition } from '@apollo/client/utilities';
import { GraphQLWsLink } from '@apollo/client/link/subscriptions';
import { createClient } from 'graphql-ws';

import Layout from './components/Layout';
import Dashboard from './pages/Dashboard';
import ClientManagement from './pages/ClientManagement';
import ChambreManagement from './pages/ChambreManagement';
import ReservationManagement from './pages/ReservationManagement';
import PerformanceTests from './pages/PerformanceTests';
import Results from './pages/Results';

// Configuration Apollo Client pour GraphQL
const wsLink = new GraphQLWsLink(
  createClient({
    url: 'ws://localhost:4000/graphql',
  })
);

const httpLink = createHttpLink({
  uri: 'http://localhost:4000/graphql',
});

const splitLink = split(
  ({ query }) => {
    const definition = getMainDefinition(query);
    return (
      definition.kind === 'OperationDefinition' &&
      definition.operation === 'subscription'
    );
  },
  wsLink,
  httpLink
);

const apolloClient = new ApolloClient({
  link: splitLink,
  cache: new InMemoryCache(),
});

// Configuration React Query
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: 1,
    },
  },
});

function App() {
  return (
    <ApolloProvider client={apolloClient}>
      <QueryClientProvider client={queryClient}>
        <Router>
          <Layout>
            <Routes>
              <Route path="/" element={<Dashboard />} />
              <Route path="/clients" element={<ClientManagement />} />
              <Route path="/chambres" element={<ChambreManagement />} />
              <Route path="/reservations" element={<ReservationManagement />} />
              <Route path="/tests" element={<PerformanceTests />} />
              <Route path="/results" element={<Results />} />
            </Routes>
          </Layout>
        </Router>
      </QueryClientProvider>
    </ApolloProvider>
  );
}

export default App;
