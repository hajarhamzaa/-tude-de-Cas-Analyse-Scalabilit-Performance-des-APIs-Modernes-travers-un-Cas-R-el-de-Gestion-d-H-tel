const clientResolvers = require('./clientResolvers');
const chambreResolvers = require('./chambreResolvers');
const reservationResolvers = require('./reservationResolvers');
const { PubSub } = require('graphql-subscriptions');
const pubsub = new PubSub();

const RESERVATION_CREEE = 'RESERVATION_CREEE';
const RESERVATION_MODIFIEE = 'RESERVATION_MODIFIEE';
const RESERVATION_ANNULEE = 'RESERVATION_ANNULEE';
const CHAMBRE_DISPONIBILITE_CHANGEE = 'CHAMBRE_DISPONIBILITE_CHANGEE';

const resolvers = {
  Query: {
    ...clientResolvers.Query,
    ...chambreResolvers.Query,
    ...reservationResolvers.Query,
  },
  
  Mutation: {
    ...clientResolvers.Mutation,
    ...chambreResolvers.Mutation,
    ...reservationResolvers.Mutation(pubsub),
  },
  
  Subscription: {
    reservationCreee: {
      subscribe: () => pubsub.asyncIterator([RESERVATION_CREEE]),
    },
    reservationModifiee: {
      subscribe: () => pubsub.asyncIterator([RESERVATION_MODIFIEE]),
    },
    reservationAnnulee: {
      subscribe: () => pubsub.asyncIterator([RESERVATION_ANNULEE]),
    },
    chambreDisponibiliteChangee: {
      subscribe: (_, { chambreId }) => {
        if (chambreId) {
          return pubsub.asyncIterator([`${CHAMBRE_DISPONIBILITE_CHANGEE}_${chambreId}`]);
        }
        return pubsub.asyncIterator([CHAMBRE_DISPONIBILITE_CHANGEE]);
      },
    },
  },
};

module.exports = resolvers;
