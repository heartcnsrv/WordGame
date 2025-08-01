-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1:3306
-- Generation Time: May 20, 2025 at 07:13 AM
-- Server version: 9.1.0
-- PHP Version: 8.3.14

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `meowstery`
--

-- --------------------------------------------------------

--
-- Table structure for table `adminaccount`
--

DROP TABLE IF EXISTS `adminaccount`;
CREATE TABLE IF NOT EXISTS `adminaccount` (
  `adminId` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `isLoggedIn` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`adminId`),
  UNIQUE KEY `username` (`username`)
) ENGINE=MyISAM AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `adminaccount`
--

INSERT INTO `adminaccount` (`adminId`, `username`, `password`, `isLoggedIn`) VALUES
(1, 'admin', 'adminpass123', 1);

-- --------------------------------------------------------

--
-- Table structure for table `gameconfiguration`
--

DROP TABLE IF EXISTS `gameconfiguration`;
CREATE TABLE IF NOT EXISTS `gameconfiguration` (
  `id` int NOT NULL,
  `waitTimeInSeconds` smallint NOT NULL,
  `roundTimeInSeconds` smallint NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=MyISAM DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `gameconfiguration`
--

INSERT INTO `gameconfiguration` (`id`, `waitTimeInSeconds`, `roundTimeInSeconds`) VALUES
(1, 15, 30);

-- --------------------------------------------------------

--
-- Table structure for table `gameservice`
--

DROP TABLE IF EXISTS `gameservice`;
CREATE TABLE IF NOT EXISTS `gameservice` (
  `gameId` bigint NOT NULL AUTO_INCREMENT,
  `sessionId` varchar(64) NOT NULL,
  `gameState` varchar(20) NOT NULL,
  `currentRound` smallint DEFAULT '1',
  `winnerId` bigint DEFAULT NULL,
  `startTime` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `endTime` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`gameId`),
  KEY `sessionId` (`sessionId`),
  KEY `winnerId` (`winnerId`)
) ENGINE=MyISAM AUTO_INCREMENT=66 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `gameservice_players`
--

DROP TABLE IF EXISTS `gameservice_players`;
CREATE TABLE IF NOT EXISTS `gameservice_players` (
  `sessionId` varchar(64) NOT NULL,
  `playerId` bigint NOT NULL,
  PRIMARY KEY (`sessionId`,`playerId`),
  KEY `playerId` (`playerId`)
) ENGINE=MyISAM DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- --------------------------------------------------------

--
-- Table structure for table `loginsession`
--

DROP TABLE IF EXISTS `loginsession`;
CREATE TABLE IF NOT EXISTS `loginsession` (
  `sessionId` varchar(64) NOT NULL,
  `username` varchar(50) NOT NULL,
  `isAdmin` tinyint(1) DEFAULT '0',
  `wasForcedLogout` tinyint(1) DEFAULT '0',
  `loginTime` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`sessionId`),
  KEY `username` (`username`)
) ENGINE=MyISAM DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `loginsession`
--

INSERT INTO `loginsession` (`sessionId`, `username`, `isAdmin`, `wasForcedLogout`, `loginTime`) VALUES
('session123', 'player1', 0, 0, '2025-05-12 11:37:33'),
('session456', 'admin1', 1, 1, '2025-05-12 11:37:33');

-- --------------------------------------------------------

--
-- Table structure for table `playeraccount`
--

DROP TABLE IF EXISTS `playeraccount`;
CREATE TABLE IF NOT EXISTS `playeraccount` (
  `playerId` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `wins` smallint DEFAULT '0',
  `isLoggedIn` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`playerId`),
  UNIQUE KEY `username` (`username`)
) ENGINE=MyISAM AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `playeraccount`
--

INSERT INTO `playeraccount` (`playerId`, `username`, `password`, `wins`, `isLoggedIn`) VALUES
(1, 'player1', 'password123', 5, 0),
(2, 'player2', 'securepass456', 2, 0),
(3, 'aki', '12345678', 0, 0),
(4, '123', '123', 0, 0),
(5, '321', '321', 0, 0),
(6, 'tralaleo', '123', 0, 0),
(7, 'jas', '123', 0, 0),
(8, 'trial', '123', 0, 0),
(9, 'player3', '000', 0, 0);

-- --------------------------------------------------------

--
-- Table structure for table `wordservice`
--

DROP TABLE IF EXISTS `wordservice`;
CREATE TABLE IF NOT EXISTS `wordservice` (
  `wordServiceId` bigint NOT NULL AUTO_INCREMENT,
  `gameId` bigint NOT NULL,
  `roundNumber` smallint NOT NULL,
  `isGuessed` tinyint(1) DEFAULT '0',
  `guessedBy` bigint DEFAULT NULL,
  `guessTime` timestamp NULL DEFAULT NULL,
  `roundStartTime` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`wordServiceId`),
  KEY `gameId` (`gameId`),
  KEY `guessedBy` (`guessedBy`)
) ENGINE=MyISAM AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
