module.exports = {
  development: {
    username: process.env.DB_USER || 'hotel_user',
    password: process.env.DB_PASSWORD || 'hotel_password',
    database: process.env.DB_NAME || 'hotel_db',
    host: process.env.DB_HOST || 'localhost',
    dialect: 'postgres',
    logging: console.log
  },
  test: {
    username: process.env.DB_USER || 'hotel_user',
    password: process.env.DB_PASSWORD || 'hotel_password',
    database: process.env.DB_NAME_TEST || 'hotel_db_test',
    host: process.env.DB_HOST || 'localhost',
    dialect: 'postgres',
    logging: false
  },
  production: {
    username: process.env.DB_USER,
    password: process.env.DB_PASSWORD,
    database: process.env.DB_NAME,
    host: process.env.DB_HOST,
    dialect: 'postgres',
    logging: false,
    pool: {
      max: 20,
      min: 5,
      acquire: 30000,
      idle: 10000
    }
  }
};
