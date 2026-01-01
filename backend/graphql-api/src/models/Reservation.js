module.exports = (sequelize, DataTypes) => {
  const Reservation = sequelize.define('Reservation', {
    id: {
      type: DataTypes.INTEGER,
      primaryKey: true,
      autoIncrement: true
    },
    clientId: {
      type: DataTypes.INTEGER,
      allowNull: false,
      references: {
        model: 'clients',
        key: 'id'
      }
    },
    chambreId: {
      type: DataTypes.INTEGER,
      allowNull: false,
      references: {
        model: 'chambres',
        key: 'id'
      }
    },
    dateDebut: {
      type: DataTypes.DATEONLY,
      allowNull: false,
      validate: {
        isDate: true,
        isAfterToday(value) {
          if (new Date(value) <= new Date()) {
            throw new Error('La date de début doit être dans le futur');
          }
        }
      }
    },
    dateFin: {
      type: DataTypes.DATEONLY,
      allowNull: false,
      validate: {
        isDate: true,
        isAfterDebut(value) {
          if (new Date(value) <= new Date(this.dateDebut)) {
            throw new Error('La date de fin doit être après la date de début');
          }
        }
      }
    },
    preferences: {
      type: DataTypes.TEXT,
      allowNull: true
    },
    statut: {
      type: DataTypes.ENUM('CONFIRMEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'),
      allowNull: false,
      defaultValue: 'CONFIRMEE'
    },
    prixTotal: {
      type: DataTypes.DECIMAL(10, 2),
      allowNull: true,
      validate: {
        min: 0,
        isDecimal: true
      }
    },
    nombrePersonnes: {
      type: DataTypes.INTEGER,
      allowNull: false,
      defaultValue: 1,
      validate: {
        min: 1,
        isInt: true
      }
    },
    dateCreation: {
      type: DataTypes.DATE,
      allowNull: false,
      defaultValue: DataTypes.NOW
    },
    dateModification: {
      type: DataTypes.DATE,
      allowNull: true
    },
    dateAnnulation: {
      type: DataTypes.DATE,
      allowNull: true
    }
  }, {
    tableName: 'reservations',
    timestamps: false,
    hooks: {
      beforeCreate: (reservation) => {
        if (reservation.nombrePersonnes === undefined) {
          reservation.nombrePersonnes = 1;
        }
        if (reservation.statut === undefined) {
          reservation.statut = 'CONFIRMEE';
        }
      },
      beforeUpdate: (reservation) => {
        reservation.dateModification = new Date();
        
        if (reservation.changed('statut') && reservation.statut === 'ANNULEE') {
          reservation.dateAnnulation = new Date();
        }
      }
    }
  });

  Reservation.prototype.estActive = function() {
    return this.statut === 'CONFIRMEE' || this.statut === 'EN_COURS';
  };

  Reservation.prototype.estAnnulee = function() {
    return this.statut === 'ANNULEE';
  };

  Reservation.prototype.annuler = function() {
    this.statut = 'ANNULEE';
    this.dateAnnulation = new Date();
    this.dateModification = new Date();
  };

  Reservation.prototype.calculerPrixTotal = async function() {
    const Chambre = sequelize.models.Chambre;
    const chambre = await Chambre.findByPk(this.chambreId);
    
    if (chambre && this.dateDebut && this.dateFin) {
      const nombreNuits = Math.ceil((new Date(this.dateFin) - new Date(this.dateDebut)) / (1000 * 60 * 60 * 24));
      this.prixTotal = parseFloat(chambre.prix) * nombreNuits;
    }
  };

  return Reservation;
};
