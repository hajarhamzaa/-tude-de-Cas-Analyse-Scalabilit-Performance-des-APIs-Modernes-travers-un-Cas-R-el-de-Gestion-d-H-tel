const Reservation = require('../models/Reservation');
const Client = require('../models/Client');
const Chambre = require('../models/Chambre');
const logger = require('../utils/logger');
const moment = require('moment');

const reservationResolvers = (pubsub) => ({
  Query: {
    reservations: async (_, { limit, offset }) => {
      try {
        const reservations = await Reservation.findAndCountAll({
          limit,
          offset,
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ],
          order: [['dateCreation', 'DESC']]
        });
        return reservations.rows;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations:', error);
        throw new Error('Impossible de récupérer les réservations');
      }
    },

    reservation: async (_, { id }) => {
      try {
        const reservation = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });
        return reservation;
      } catch (error) {
        logger.error('Erreur lors de la récupération de la réservation:', error);
        throw new Error('Réservation non trouvée');
      }
    },

    reservationsParClient: async (_, { clientId }) => {
      try {
        const reservations = await Reservation.findAll({
          where: { clientId },
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ],
          order: [['dateCreation', 'DESC']]
        });
        return reservations;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations du client:', error);
        throw new Error('Impossible de récupérer les réservations du client');
      }
    },

    reservationsParChambre: async (_, { chambreId }) => {
      try {
        const reservations = await Reservation.findAll({
          where: { chambreId },
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ],
          order: [['dateCreation', 'DESC']]
        });
        return reservations;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations de la chambre:', error);
        throw new Error('Impossible de récupérer les réservations de la chambre');
      }
    },

    reservationsActives: async (_, { date }) => {
      try {
        const targetDate = moment(date).toDate();
        const reservations = await Reservation.findAll({
          where: {
            dateDebut: { [require('sequelize').Op.lte]: targetDate },
            dateFin: { [require('sequelize').Op.gte]: targetDate },
            statut: { [require('sequelize').Op.ne]: 'ANNULEE' }
          },
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });
        return reservations;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations actives:', error);
        throw new Error('Impossible de récupérer les réservations actives');
      }
    },

    reservationsParStatut: async (_, { statut }) => {
      try {
        const reservations = await Reservation.findAll({
          where: { statut },
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ],
          order: [['dateCreation', 'DESC']]
        });
        return reservations;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations par statut:', error);
        throw new Error('Impossible de récupérer les réservations par statut');
      }
    },

    reservationsParPeriode: async (_, { debut, fin }) => {
      try {
        const dateDebut = moment(debut).toDate();
        const dateFin = moment(fin).toDate();
        
        const reservations = await Reservation.findAll({
          where: {
            dateDebut: { [require('sequelize').Op.between]: [dateDebut, dateFin] }
          },
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ],
          order: [['dateDebut', 'ASC']]
        });
        return reservations;
      } catch (error) {
        logger.error('Erreur lors de la récupération des réservations par période:', error);
        throw new Error('Impossible de récupérer les réservations par période');
      }
    },

    statistiquesReservations: async () => {
      try {
        const totalReservations = await Reservation.count();
        const reservationsConfirmees = await Reservation.count({ where: { statut: 'CONFIRMEE' } });
        const reservationsAnnulees = await Reservation.count({ where: { statut: 'ANNULEE' } });
        
        return `Total réservations: ${totalReservations}, Confirmées: ${reservationsConfirmees}, Annulées: ${reservationsAnnulees}`;
      } catch (error) {
        logger.error('Erreur lors du calcul des statistiques des réservations:', error);
        throw new Error('Impossible de calculer les statistiques des réservations');
      }
    },
  },

  Mutation: {
    creerReservation: async (_, { clientId, chambreId, dateDebut, dateFin, preferences, nombrePersonnes }) => {
      try {
        // Vérifier que le client existe
        const client = await Client.findByPk(clientId);
        if (!client) {
          throw new Error('Client non trouvé');
        }

        // Vérifier que la chambre existe et est disponible
        const chambre = await Chambre.findByPk(chambreId);
        if (!chambre) {
          throw new Error('Chambre non trouvée');
        }
        if (!chambre.disponible) {
          throw new Error('La chambre n\'est pas disponible');
        }

        // Vérifier les conflits de dates
        const debutDate = moment(dateDebut).toDate();
        const finDate = moment(dateFin).toDate();

        if (moment(debutDate).isBefore(moment(), 'day')) {
          throw new Error('La date de début doit être dans le futur');
        }

        if (moment(debutDate).isAfter(finDate)) {
          throw new Error('La date de début doit être antérieure à la date de fin');
        }

        const reservationsConflictuelles = await Reservation.findAll({
          where: {
            chambreId,
            statut: { [require('sequelize').Op.ne]: 'ANNULEE' },
            [require('sequelize').Op.or]: [
              {
                dateDebut: { [require('sequelize').Op.between]: [debutDate, finDate] }
              },
              {
                dateFin: { [require('sequelize').Op.between]: [debutDate, finDate] }
              },
              {
                [require('sequelize').Op.and]: [
                  { dateDebut: { [require('sequelize').Op.lte]: debutDate } },
                  { dateFin: { [require('sequelize').Op.gte]: finDate } }
                ]
              }
            ]
          }
        });

        if (reservationsConflictuelles.length > 0) {
          throw new Error('La chambre est déjà réservée pour cette période');
        }

        // Calculer le prix total
        const nombreNuits = moment(finDate).diff(moment(debutDate), 'days');
        const prixTotal = chambre.prix * nombreNuits;

        const reservation = await Reservation.create({
          clientId,
          chambreId,
          dateDebut: debutDate,
          dateFin: finDate,
          preferences,
          statut: 'CONFIRMEE',
          prixTotal,
          nombrePersonnes: nombrePersonnes || 1,
          dateCreation: new Date(),
        });

        const reservationComplete = await Reservation.findByPk(reservation.id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        // Publier l'événement de réservation créée
        pubsub.publish('RESERVATION_CREEE', { reservationCreee: reservationComplete });

        logger.info(`Réservation créée: ${reservation.id} - Client: ${clientId}, Chambre: ${chambreId}`);
        return reservationComplete;
      } catch (error) {
        logger.error('Erreur lors de la création de la réservation:', error);
        throw new Error('Impossible de créer la réservation');
      }
    },

    modifierReservation: async (_, { id, clientId, chambreId, dateDebut, dateFin, preferences, nombrePersonnes }) => {
      try {
        const reservation = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        if (!reservation) {
          throw new Error('Réservation non trouvée');
        }

        if (reservation.statut === 'ANNULEE') {
          throw new Error('Impossible de modifier une réservation annulée');
        }

        const updateData = { dateModification: new Date() };

        if (clientId && clientId !== reservation.clientId) {
          const client = await Client.findByPk(clientId);
          if (!client) {
            throw new Error('Client non trouvé');
          }
          updateData.clientId = clientId;
        }

        if (chambreId && chambreId !== reservation.chambreId) {
          const chambre = await Chambre.findByPk(chambreId);
          if (!chambre) {
            throw new Error('Chambre non trouvée');
          }
          if (!chambre.disponible) {
            throw new Error('La nouvelle chambre n\'est pas disponible');
          }
          updateData.chambreId = chambreId;
        }

        if (dateDebut) {
          const debutDate = moment(dateDebut).toDate();
          if (moment(debutDate).isBefore(moment(), 'day')) {
            throw new Error('La date de début doit être dans le futur');
          }
          updateData.dateDebut = debutDate;
        }

        if (dateFin) {
          const finDate = moment(dateFin).toDate();
          updateData.dateFin = finDate;
        }

        // Vérifier les conflits si les dates ou la chambre ont changé
        if (updateData.chambreId || updateData.dateDebut || updateData.dateFin) {
          const finalChambreId = updateData.chambreId || reservation.chambreId;
          const finalDateDebut = updateData.dateDebut || reservation.dateDebut;
          const finalDateFin = updateData.dateFin || reservation.dateFin;

          if (moment(finalDateDebut).isAfter(finalDateFin)) {
            throw new Error('La date de début doit être antérieure à la date de fin');
          }

          const reservationsConflictuelles = await Reservation.findAll({
            where: {
              id: { [require('sequelize').Op.ne]: id },
              chambreId: finalChambreId,
              statut: { [require('sequelize').Op.ne]: 'ANNULEE' },
              [require('sequelize').Op.or]: [
                {
                  dateDebut: { [require('sequelize').Op.between]: [finalDateDebut, finalDateFin] }
                },
                {
                  dateFin: { [require('sequelize').Op.between]: [finalDateDebut, finalDateFin] }
                },
                {
                  [require('sequelize').Op.and]: [
                    { dateDebut: { [require('sequelize').Op.lte]: finalDateDebut } },
                    { dateFin: { [require('sequelize').Op.gte]: finalDateFin } }
                  ]
                }
              ]
            }
          });

          if (reservationsConflictuelles.length > 0) {
            throw new Error('La chambre est déjà réservée pour cette période');
          }

          // Recalculer le prix total
          const chambre = await Chambre.findByPk(finalChambreId);
          const nombreNuits = moment(finalDateFin).diff(moment(finalDateDebut), 'days');
          updateData.prixTotal = chambre.prix * nombreNuits;
        }

        if (preferences !== undefined) {
          updateData.preferences = preferences;
        }

        if (nombrePersonnes !== undefined) {
          updateData.nombrePersonnes = nombrePersonnes;
        }

        await reservation.update(updateData);

        const reservationModifiee = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        // Publier l'événement de réservation modifiée
        pubsub.publish('RESERVATION_MODIFIEE', { reservationModifiee });

        logger.info(`Réservation modifiée: ${id}`);
        return reservationModifiee;
      } catch (error) {
        logger.error('Erreur lors de la modification de la réservation:', error);
        throw new Error('Impossible de modifier la réservation');
      }
    },

    supprimerReservation: async (_, { id }) => {
      try {
        const reservation = await Reservation.findByPk(id);
        if (!reservation) {
          throw new Error('Réservation non trouvée');
        }

        await reservation.update({
          statut: 'ANNULEE',
          dateAnnulation: new Date(),
          dateModification: new Date()
        });

        // Rendre la chambre disponible
        const chambre = await Chambre.findByPk(reservation.chambreId);
        if (chambre) {
          await chambre.update({ disponible: true, dateModification: new Date() });
        }

        const reservationAnnulee = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        // Publier l'événement de réservation annulée
        pubsub.publish('RESERVATION_ANNULEE', { reservationAnnulee });

        logger.info(`Réservation supprimée: ${id}`);
        return true;
      } catch (error) {
        logger.error('Erreur lors de la suppression de la réservation:', error);
        throw new Error('Impossible de supprimer la réservation');
      }
    },

    annulerReservation: async (_, { id }) => {
      try {
        const reservation = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        if (!reservation) {
          throw new Error('Réservation non trouvée');
        }

        await reservation.update({
          statut: 'ANNULEE',
          dateAnnulation: new Date(),
          dateModification: new Date()
        });

        // Rendre la chambre disponible
        if (reservation.chambre) {
          await reservation.chambre.update({ 
            disponible: true, 
            dateModification: new Date() 
          });
        }

        const reservationAnnulee = await Reservation.findByPk(id, {
          include: [
            { model: Client, as: 'client' },
            { model: Chambre, as: 'chambre' }
          ]
        });

        // Publier l'événement de réservation annulée
        pubsub.publish('RESERVATION_ANNULEE', { reservationAnnulee });

        logger.info(`Réservation annulée: ${id}`);
        return reservationAnnulee;
      } catch (error) {
        logger.error('Erreur lors de l\'annulation de la réservation:', error);
        throw new Error('Impossible d\'annuler la réservation');
      }
    },
  },
});

module.exports = reservationResolvers;
