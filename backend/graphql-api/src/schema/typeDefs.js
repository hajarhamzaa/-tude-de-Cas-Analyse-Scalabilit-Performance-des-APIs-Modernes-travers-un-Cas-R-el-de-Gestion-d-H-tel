const { gql } = require('apollo-server-express');
const { GraphQLScalarType } = require('graphql');
const { Kind } = require('graphql/language');

const DateScalar = new GraphQLScalarType({
  name: 'Date',
  description: 'Date custom scalar type',
  serialize(value) {
    return value.toISOString();
  },
  parseValue(value) {
    return new Date(value);
  },
  parseLiteral(ast) {
    if (ast.kind === Kind.STRING) {
      return new Date(ast.value);
    }
    return null;
  },
});

const typeDefs = gql`
  scalar Date

  type Client {
    id: ID!
    nom: String!
    prenom: String!
    email: String!
    telephone: String!
    dateCreation: Date!
    dateModification: Date
    reservations: [Reservation!]!
  }

  type Chambre {
    id: ID!
    type: String!
    prix: Float!
    disponible: Boolean!
    capacite: Int!
    description: String
    numero: String!
    etage: Int
    dateCreation: Date!
    dateModification: Date
    reservations: [Reservation!]!
  }

  enum StatutReservation {
    CONFIRMEE
    EN_COURS
    TERMINEE
    ANNULEE
  }

  type Reservation {
    id: ID!
    client: Client!
    chambre: Chambre!
    dateDebut: Date!
    dateFin: Date!
    preferences: String
    statut: StatutReservation!
    prixTotal: Float!
    nombrePersonnes: Int!
    dateCreation: Date!
    dateModification: Date
    dateAnnulation: Date
  }

  type Query {
    # Queries Clients
    clients(limit: Int = 20, offset: Int = 0): [Client!]!
    client(id: ID!): Client
    clientParEmail(email: String!): Client
    rechercherClients(nom: String, prenom: String): [Client!]!
    
    # Queries Chambres
    chambres: [Chambre!]!
    chambre(id: ID!): Chambre
    chambresDisponibles: [Chambre!]!
    chambresParType(type: String!): [Chambre!]!
    chambresParPrixMax(prixMax: Float!): [Chambre!]!
    chambresParCapaciteMin(capaciteMin: Int!): [Chambre!]!
    
    # Queries Réservations
    reservations(limit: Int = 20, offset: Int = 0): [Reservation!]!
    reservation(id: ID!): Reservation
    reservationsParClient(clientId: ID!): [Reservation!]!
    reservationsParChambre(chambreId: ID!): [Reservation!]!
    reservationsActives(date: String!): [Reservation!]!
    reservationsParStatut(statut: StatutReservation!): [Reservation!]!
    reservationsParPeriode(debut: String!, fin: String!): [Reservation!]!
    
    # Statistiques
    statistiquesChambres: String!
    statistiquesReservations: String!
  }

  type Mutation {
    # Mutations Clients
    creerClient(
      nom: String!
      prenom: String!
      email: String!
      telephone: String!
    ): Client!
    
    modifierClient(
      id: ID!
      nom: String
      prenom: String
      email: String
      telephone: String
    ): Client!
    
    supprimerClient(id: ID!): Boolean!

    # Mutations Chambres
    creerChambre(
      type: String!
      prix: Float!
      disponible: Boolean = true
      capacite: Int!
      description: String
      numero: String!
      etage: Int
    ): Chambre!
    
    modifierChambre(
      id: ID!
      type: String
      prix: Float
      disponible: Boolean
      capacite: Int
      description: String
      numero: String
      etage: Int
    ): Chambre!
    
    modifierDisponibiliteChambre(id: ID!, disponible: Boolean!): Chambre!
    supprimerChambre(id: ID!): Boolean!

    # Mutations Réservations
    creerReservation(
      clientId: ID!
      chambreId: ID!
      dateDebut: String!
      dateFin: String!
      preferences: String
      nombrePersonnes: Int = 1
    ): Reservation!
    
    modifierReservation(
      id: ID!
      clientId: ID
      chambreId: ID
      dateDebut: String
      dateFin: String
      preferences: String
      nombrePersonnes: Int
    ): Reservation!
    
    supprimerReservation(id: ID!): Boolean!
    annulerReservation(id: ID!): Reservation!
  }

  type Subscription {
    # Subscriptions pour le temps réel
    reservationCreee: Reservation!
    reservationModifiee: Reservation!
    reservationAnnulee: Reservation!
    chambreDisponibiliteChangee(chambreId: ID): Chambre!
  }
`;

module.exports = typeDefs;
