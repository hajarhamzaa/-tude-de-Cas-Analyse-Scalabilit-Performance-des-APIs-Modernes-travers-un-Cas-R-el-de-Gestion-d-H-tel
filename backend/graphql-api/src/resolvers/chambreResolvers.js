const Chambre = require('../models/Chambre');
const Reservation = require('../models/Reservation');
const logger = require('../utils/logger');

const chambreResolvers = {
  Query: {
    chambres: async () => {
      try {
        const chambres = await Chambre.findAll({
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambres;
      } catch (error) {
        logger.error('Erreur lors de la récupération des chambres:', error);
        throw new Error('Impossible de récupérer les chambres');
      }
    },

    chambre: async (_, { id }) => {
      try {
        const chambre = await Chambre.findByPk(id, {
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambre;
      } catch (error) {
        logger.error('Erreur lors de la récupération de la chambre:', error);
        throw new Error('Chambre non trouvée');
      }
    },

    chambresDisponibles: async () => {
      try {
        const chambres = await Chambre.findAll({
          where: { disponible: true },
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambres;
      } catch (error) {
        logger.error('Erreur lors de la récupération des chambres disponibles:', error);
        throw new Error('Impossible de récupérer les chambres disponibles');
      }
    },

    chambresParType: async (_, { type }) => {
      try {
        const chambres = await Chambre.findAll({
          where: { 
            type: { [require('sequelize').Op.iLike]: `%${type}%` },
            disponible: true 
          },
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambres;
      } catch (error) {
        logger.error('Erreur lors de la recherche des chambres par type:', error);
        throw new Error('Impossible de rechercher les chambres par type');
      }
    },

    chambresParPrixMax: async (_, { prixMax }) => {
      try {
        const chambres = await Chambre.findAll({
          where: { 
            prix: { [require('sequelize').Op.lte]: prixMax },
            disponible: true 
          },
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambres;
      } catch (error) {
        logger.error('Erreur lors de la recherche des chambres par prix:', error);
        throw new Error('Impossible de rechercher les chambres par prix');
      }
    },

    chambresParCapaciteMin: async (_, { capaciteMin }) => {
      try {
        const chambres = await Chambre.findAll({
          where: { 
            capacite: { [require('sequelize').Op.gte]: capaciteMin },
            disponible: true 
          },
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
        return chambres;
      } catch (error) {
        logger.error('Erreur lors de la recherche des chambres par capacité:', error);
        throw new Error('Impossible de rechercher les chambres par capacité');
      }
    },

    statistiquesChambres: async () => {
      try {
        const totalChambres = await Chambre.count();
        const chambresDisponibles = await Chambre.count({ where: { disponible: true } });
        const tauxDisponibilite = totalChambres > 0 ? (chambresDisponibles / totalChambres) * 100 : 0;
        
        return `Total chambres: ${totalChambres}, Disponibles: ${chambresDisponibles}, Taux disponibilité: ${tauxDisponibilite.toFixed(2)}%`;
      } catch (error) {
        logger.error('Erreur lors du calcul des statistiques des chambres:', error);
        throw new Error('Impossible de calculer les statistiques des chambres');
      }
    },
  },

  Mutation: {
    creerChambre: async (_, { type, prix, disponible, capacite, description, numero, etage }) => {
      try {
        const existingChambre = await Chambre.findOne({ where: { numero } });
        if (existingChambre) {
          throw new Error('Une chambre avec ce numéro existe déjà');
        }

        const chambre = await Chambre.create({
          type,
          prix,
          disponible: disponible !== undefined ? disponible : true,
          capacite,
          description,
          numero,
          etage,
          dateCreation: new Date(),
        });

        logger.info(`Chambre créée: ${chambre.id} - ${numero}`);
        return chambre;
      } catch (error) {
        logger.error('Erreur lors de la création de la chambre:', error);
        throw new Error('Impossible de créer la chambre');
      }
    },

    modifierChambre: async (_, { id, type, prix, disponible, capacite, description, numero, etage }) => {
      try {
        const chambre = await Chambre.findByPk(id);
        if (!chambre) {
          throw new Error('Chambre non trouvée');
        }

        if (numero && numero !== chambre.numero) {
          const existingChambre = await Chambre.findOne({ where: { numero } });
          if (existingChambre) {
            throw new Error('Une chambre avec ce numéro existe déjà');
          }
        }

        const updateData = {
          ...(type && { type }),
          ...(prix && { prix }),
          ...(disponible !== undefined && { disponible }),
          ...(capacite && { capacite }),
          ...(description !== undefined && { description }),
          ...(numero && { numero }),
          ...(etage !== undefined && { etage }),
          dateModification: new Date(),
        };

        await chambre.update(updateData);
        logger.info(`Chambre modifiée: ${id}`);
        return await Chambre.findByPk(id, {
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
      } catch (error) {
        logger.error('Erreur lors de la modification de la chambre:', error);
        throw new Error('Impossible de modifier la chambre');
      }
    },

    modifierDisponibiliteChambre: async (_, { id, disponible }) => {
      try {
        const chambre = await Chambre.findByPk(id);
        if (!chambre) {
          throw new Error('Chambre non trouvée');
        }

        await chambre.update({ 
          disponible, 
          dateModification: new Date() 
        });
        
        logger.info(`Disponibilité de la chambre ${id} modifiée: ${disponible}`);
        return await Chambre.findByPk(id, {
          include: [{
            model: Reservation,
            as: 'reservations'
          }]
        });
      } catch (error) {
        logger.error('Erreur lors de la modification de la disponibilité:', error);
        throw new Error('Impossible de modifier la disponibilité de la chambre');
      }
    },

    supprimerChambre: async (_, { id }) => {
      try {
        const chambre = await Chambre.findByPk(id);
        if (!chambre) {
          throw new Error('Chambre non trouvée');
        }

        const reservationCount = await Reservation.count({ where: { chambreId: id } });
        if (reservationCount > 0) {
          throw new Error('Impossible de supprimer une chambre avec des réservations actives');
        }

        await chambre.destroy();
        logger.info(`Chambre supprimée: ${id}`);
        return true;
      } catch (error) {
        logger.error('Erreur lors de la suppression de la chambre:', error);
        throw new Error('Impossible de supprimer la chambre');
      }
    },
  },
};

module.exports = chambreResolvers;
