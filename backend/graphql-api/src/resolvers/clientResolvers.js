const Client = require('../models/Client');
const Reservation = require('../models/Reservation');
const logger = require('../utils/logger');

const clientResolvers = {
  Query: {
    clients: async (_, { limit, offset }) => {
      try {
        const clients = await Client.findAndCountAll({
          limit,
          offset,
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return clients.rows;
      } catch (error) {
        logger.error('Erreur lors de la récupération des clients:', error);
        throw new Error('Impossible de récupérer les clients');
      }
    },

    client: async (_, { id }) => {
      try {
        const client = await Client.findByPk(id, {
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return client;
      } catch (error) {
        logger.error('Erreur lors de la récupération du client:', error);
        throw new Error('Client non trouvé');
      }
    },

    clientParEmail: async (_, { email }) => {
      try {
        const client = await Client.findOne({
          where: { email },
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return client;
      } catch (error) {
        logger.error('Erreur lors de la recherche du client par email:', error);
        throw new Error('Client non trouvé');
      }
    },

    rechercherClients: async (_, { nom, prenom }) => {
      try {
        const whereClause = {};
        if (nom) whereClause.nom = { [require('sequelize').Op.iLike]: `%${nom}%` };
        if (prenom) whereClause.prenom = { [require('sequelize').Op.iLike]: `%${prenom}%` };

        const clients = await Client.findAll({
          where: whereClause,
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return clients;
      } catch (error) {
        logger.error('Erreur lors de la recherche des clients:', error);
        throw new Error('Impossible de rechercher les clients');
      }
    },
  },

  Mutation: {
    creerClient: async (_, { nom, prenom, email, telephone }) => {
      try {
        const existingClient = await Client.findOne({ where: { email } });
        if (existingClient) {
          throw new Error('Un client avec cet email existe déjà');
        }

        const client = await Client.create({
          nom,
          prenom,
          email,
          telephone,
          dateCreation: new Date(),
        });

        logger.info(`Client créé: ${client.id} - ${email}`);
        return client;
      } catch (error) {
        logger.error('Erreur lors de la création du client:', error);
        throw new Error('Impossible de créer le client');
      }
    },

    modifierClient: async (_, { id, nom, prenom, email, telephone }) => {
      try {
        const client = await Client.findByPk(id);
        if (!client) {
          throw new Error('Client non trouvé');
        }

        if (email && email !== client.email) {
          const existingClient = await Client.findOne({ where: { email } });
          if (existingClient) {
            throw new Error('Un client avec cet email existe déjà');
          }
        }

        const updateData = {
          ...(nom && { nom }),
          ...(prenom && { prenom }),
          ...(email && { email }),
          ...(telephone && { telephone }),
          dateModification: new Date(),
        };

        await client.update(updateData);
        logger.info(`Client modifié: ${id}`);
        return await Client.findByPk(id, {
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
      } catch (error) {
        logger.error('Erreur lors de la modification du client:', error);
        throw new Error('Impossible de modifier le client');
      }
    },

    supprimerClient: async (_, { id }) => {
      try {
        const client = await Client.findByPk(id);
        if (!client) {
          throw new Error('Client non trouvé');
        }

        const reservationCount = await Reservation.count({ where: { clientId: id } });
        if (reservationCount > 0) {
          throw new Error('Impossible de supprimer un client avec des réservations actives');
        }

        await client.destroy();
        logger.info(`Client supprimé: ${id}`);
        return true;
      } catch (error) {
        logger.error('Erreur lors de la suppression du client:', error);
        throw new Error('Impossible de supprimer le client');
      }
    },
  },
};

module.exports = clientResolvers;
