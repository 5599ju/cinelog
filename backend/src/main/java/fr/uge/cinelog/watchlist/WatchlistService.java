package fr.uge.cinelog.watchlist;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.model.Watchlist;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;

@Service
@Transactional
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final UserRepository userRepository;
    private final TitleRepository titleRepository;

    public WatchlistService(WatchlistRepository watchlistRepository, UserRepository userRepository,
            TitleRepository titleRepository) {
        this.watchlistRepository = Objects.requireNonNull(watchlistRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.titleRepository = Objects.requireNonNull(titleRepository);
    }

    @Transactional(readOnly = true)
    public List<WatchlistDto> list(long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId);
        }
        return watchlistRepository.findByUser_IdOrderByAddedAtDesc(userId).stream()
                .map(WatchlistDto::from)
                .toList();
    }

    public WatchlistDto add(long userId, long titleId, WatchlistStatus status) {
        checkStatus(status);
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId));
        var title = titleRepository.findById(titleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Titre inconnu : " + titleId));
        if (watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Titre déjà dans la watchlist : " + titleId);
        }
        try {
            return WatchlistDto.from(watchlistRepository.saveAndFlush(new Watchlist(user, title, status)));
        } catch (DataIntegrityViolationException _) {
            // 2 ajouts du meme titre en meme temps les deux passent le test au-dessus,
            // la base refuse le 2e (cle primaire user_id + title_id) -> 409 au lieu d'une erreur 500
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Titre déjà dans la watchlist : " + titleId);
        }
    }

    public WatchlistDto changeStatus(long userId, long titleId, WatchlistStatus status) {
        checkStatus(status);
        var entry = entry(userId, titleId);
        entry.changeStatus(status);
        return WatchlistDto.from(entry);
    }

    public WatchlistDto changeWatchedDate(long userId, long titleId, LocalDate date) {
        checkDate(date);
        var entry = entry(userId, titleId);
        try {
            entry.changeWatchedDate(date);
        } catch (IllegalArgumentException _) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date de visionnage dans le futur : " + date);
        } catch (IllegalStateException _) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Titre pas encore vu : " + titleId);
        }
        return WatchlistDto.from(entry);
    }

    public WatchlistDto rate(long userId, long titleId, int stars) {
        var entry = entry(userId, titleId);
        try {
            entry.rate(stars);
        } catch (IllegalArgumentException _) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Note invalide : 1 à 5 étoiles");
        } catch (IllegalStateException _) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Titre pas encore vu : " + titleId);
        }
        return WatchlistDto.from(entry);
    }

    public void remove(long userId, long titleId) {
        watchlistRepository.delete(entry(userId, titleId));
    }

    public void clear(long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId);
        }
        watchlistRepository.deleteByUser_Id(userId);
    }

    // Etat actuel du titre dans la watchlist (absent s'il n'y est pas), pris avant une action à annuler
    @Transactional(readOnly = true)
    public WatchlistSnapshot snapshot(long userId, long titleId) {
        return watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId)
                .map(w -> new WatchlistSnapshot(titleId, w.getStatus(), w.getRating(), w.getAddedAt(),
                        w.getWatchedAt(), w.getRatedAt()))
                .orElseGet(() -> WatchlistSnapshot.absent(titleId));
    }

    public void restore(long userId, WatchlistSnapshot snapshot) {
        Objects.requireNonNull(snapshot);
        var current = watchlistRepository.findByUser_IdAndTitle_Id(userId, snapshot.titleId());
        if (snapshot.isAbsent()) {
            current.ifPresent(watchlistRepository::delete);
            return;
        }
        var entry = current.orElseGet(() -> {
            var user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId));
            var title = titleRepository.findById(snapshot.titleId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Titre inconnu : " + snapshot.titleId()));
            return watchlistRepository.save(new Watchlist(user, title, snapshot.status()));
        });
        entry.restore(snapshot.status(), snapshot.rating(),
                Objects.requireNonNullElse(snapshot.addedAt(), entry.getAddedAt()), snapshot.watchedAt(), snapshot.ratedAt());
    }

    private Watchlist entry(long userId, long titleId) {
        return watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Titre absent de la watchlist : " + titleId));
    }

    private static void checkStatus(WatchlistStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut obligatoire");
        }
    }

    private static void checkDate(LocalDate date) {
        if (date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date obligatoire");
        }
    }
}