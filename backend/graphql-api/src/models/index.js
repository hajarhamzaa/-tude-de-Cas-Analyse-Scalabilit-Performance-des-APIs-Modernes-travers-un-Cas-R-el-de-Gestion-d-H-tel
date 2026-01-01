const { Sequelize } = require('sequelize');
const config = require('../config/database');

const env = process.env.NODE_ENV || 'development';
const dbConfig = config[env];

const sequelize = new Sequelize(
  dbConfig.database,
  dbConfig.username,
  dbConfig.password,
  {
    host: dbConfig.host,
    dialect: dbConfig.dialect,
    logging: env === 'development' ? console.log : false,
    pool: {
      max: 20,
      min: 5,
      acquire: 30000,
      idle: 10000
    }
  }
);

const Client = require('./Client')(sequelize, Sequelize.DataTypes);
const Chambre = require('./Chambre')(sequelize, Sequelize.DataTypes);
const Reservation = require('./Reservation')(sequelize, Sequelize.DataTypes);

// Définir les associations
Client.hasMany(Reservation, { foreignKey: 'clientId', as: 'reservations' });
Reservation.belongsTo(Client, { foreignKey: 'clientId', as: 'client' });

Chambre.hasMany(Reservation, { foreignKey: 'chambreId', as: 'reservations' });
Reservation.belongsTo(Chambre, { foreignKey: 'chambreId', as: 'chambre' });

const db = {
  sequelize,
  Sequelize,
  Client,
  Chambre,
  Reservation
};

module.exports = db;
