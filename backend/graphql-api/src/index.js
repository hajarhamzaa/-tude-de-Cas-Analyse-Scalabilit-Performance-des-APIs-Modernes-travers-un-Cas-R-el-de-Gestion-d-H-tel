const express = require('express');
const { ApolloServer } = require('@apollo/server');
const { expressMiddleware } = require('@apollo/server/express4');
const { ApolloServerPluginDrainHttpServer } = require('@apollo/server/plugin/drainHttpServer');
const http = require('http');
const cors = require('cors');
const helmet = require('helmet');
const compression = require('compression');
const rateLimit = require('express-rate-limit');
const depthLimit = require('graphql-depth-limit');
const { createPrometheusPlugin } = require('apollo-metrics');
const client = require('prom-client');
require('dotenv').config();

const typeDefs = require('./schema/typeDefs');
const resolvers = require('./resolvers');
const connectDB = require('./config/database');
const logger = require('./utils/logger');

const app = express();
const httpServer = http.createServer(app);

// Configuration du rate limiting
const limiter = rateLimit({
  windowMs: 15 * 60 * 1000, // 15 minutes
  max: 1000, // Limite chaque IP à 1000 requêtes par fenêtre
  message: 'Trop de requêtes depuis cette IP, veuillez réessayer plus tard.'
});

// Middleware
app.use(helmet());
app.use(compression());
app.use(cors());
app.use(limiter);

// Metrics Prometheus
const register = new client.Registry();
client.collectDefaultMetrics({ register });

const httpRequestDuration = new client.Histogram({
  name: 'http_request_duration_seconds',
  help: 'Duration of HTTP requests in seconds',
  labelNames: ['method', 'route', 'status_code'],
  registers: [register]
});

const graphqlQueryDuration = new client.Histogram({
  name: 'graphql_query_duration_seconds',
  help: 'Duration of GraphQL queries in seconds',
  labelNames: ['operation_name', 'operation_type'],
  registers: [register]
});

// Endpoint pour les métriques
app.get('/metrics', async (req, res) => {
  res.set('Content-Type', register.contentType);
  res.end(await register.metrics());
});

// Création du serveur Apollo
const server = new ApolloServer({
  typeDefs,
  resolvers,
  plugins: [
    ApolloServerPluginDrainHttpServer({ httpServer }),
    createPrometheusPlugin({
      register,
      includeArgs: true,
      includeResult: false,
    }),
  ],
  validationRules: [depthLimit(7)],
  introspection: true,
});

async function startServer() {
  await server.start();
  
  app.use(
    '/graphql',
    cors(),
    express.json(),
    expressMiddleware(server, {
      context: async ({ req }) => {
        const start = Date.now();
        return {
          req,
          startTime: start,
          metrics: {
            httpRequestDuration,
            graphqlQueryDuration,
          },
        };
      },
    }),
  );

  // Health check endpoint
  app.get('/health', (req, res) => {
    res.status(200).json({ 
      status: 'healthy', 
      service: 'hotel-graphql-api',
      timestamp: new Date().toISOString()
    });
  });

  const PORT = process.env.PORT || 4000;
  
  await new Promise((resolve) => {
    httpServer.listen({ port: PORT }, resolve);
  });

  logger.info(`🚀 Serveur GraphQL prêt sur http://localhost:${PORT}/graphql`);
  logger.info(`📊 Métriques disponibles sur http://localhost:${PORT}/metrics`);
  logger.info(`🏥 Health check sur http://localhost:${PORT}/health`);
}

// Connexion à la base de données
connectDB().then(() => {
  startServer().catch((error) => {
    logger.error('Erreur lors du démarrage du serveur:', error);
    process.exit(1);
  });
}).catch((error) => {
  logger.error('Erreur de connexion à la base de données:', error);
  process.exit(1);
});

// Gestion gracieuse de l'arrêt
process.on('SIGTERM', async () => {
  logger.info('SIGTERM reçu. Arrêt gracieux du serveur...');
  await server.stop();
  httpServer.close(() => {
    logger.info('Serveur HTTP fermé');
    process.exit(0);
  });
});

process.on('SIGINT', async () => {
  logger.info('SIGINT reçu. Arrêt gracieux du serveur...');
  await server.stop();
  httpServer.close(() => {
    logger.info('Serveur HTTP fermé');
    process.exit(0);
  });
});
