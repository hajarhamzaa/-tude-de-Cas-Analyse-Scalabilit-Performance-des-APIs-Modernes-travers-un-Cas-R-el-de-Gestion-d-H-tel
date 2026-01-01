module.exports = (sequelize, DataTypes) => {
  const Chambre = sequelize.define('Chambre', {
    id: {
      type: DataTypes.INTEGER,
      primaryKey: true,
      autoIncrement: true
    },
    type: {
      type: DataTypes.STRING(50),
      allowNull: false,
      validate: {
        notEmpty: true,
        len: [1, 50]
      }
    },
    prix: {
      type: DataTypes.DECIMAL(10, 2),
      allowNull: false,
      validate: {
        min: 0,
        isDecimal: true
      }
    },
    disponible: {
      type: DataTypes.BOOLEAN,
      allowNull: false,
      defaultValue: true
    },
    capacite: {
      type: DataTypes.INTEGER,
      allowNull: false,
      validate: {
        min: 1,
        isInt: true
      }
    },
    description: {
      type: DataTypes.TEXT,
      allowNull: true
    },
    numero: {
      type: DataTypes.STRING,
      allowNull: false,
      unique: true,
      validate: {
        notEmpty: true
      }
    },
    etage: {
      type: DataTypes.INTEGER,
      allowNull: true,
      validate: {
        min: 0,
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
    }
  }, {
    tableName: 'chambres',
    timestamps: false,
    hooks: {
      beforeCreate: (chambre) => {
        if (chambre.disponible === undefined) {
          chambre.disponible = true;
        }
      },
      beforeUpdate: (chambre) => {
        chambre.dateModification = new Date();
      }
    }
  });

  Chambre.prototype.isDisponible = function() {
    return this.disponible;
  };

  Chambre.prototype.setDisponible = function(disponible) {
    this.disponible = disponible;
  };

  return Chambre;
};
