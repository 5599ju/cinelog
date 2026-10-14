package fr.uge.cinelog.exception;

import java.io.Serial;

public final class UserExceptions {

    private UserExceptions() {
        throw new AssertionError("Classe conteneur : pas d'instance");
    }

    public static final class NotFound extends RuntimeException {
        @Serial
        private static final long serialVersionUID = 1L;

        public NotFound(String pseudo) {
            super("Utilisateur inconnu : " + pseudo);
        }
    }

    public static final class PseudoTaken extends RuntimeException {
        @Serial
        private static final long serialVersionUID = 1L;

        public PseudoTaken(String pseudo) {
            super("Pseudo déjà pris : " + pseudo);
        }
    }

    public static final class InvalidPseudo extends RuntimeException {
        @Serial
        private static final long serialVersionUID = 1L;

        public InvalidPseudo() {
            super("Pseudo invalide : 3 à 20 caractères (lettres, chiffres, _ ou -)");
        }
    }

}