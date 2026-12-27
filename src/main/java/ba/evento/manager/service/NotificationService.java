package ba.evento.manager.service;

import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.model.Notification;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.User;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class NotificationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private final PromotionDao promotionDao = new PromotionDao();


    public List<Notification> forUser(User user) {
        if (user.isManager()) {
            // menadzer ce dobijati obavijesti o predanim izvjestajima
            return List.of();
        }
        return build(user, promotionDao.findAll(user.cityId()), LocalDate.now());
    }


    static List<Notification> build(User user, List<Promotion> promotions, LocalDate today) {
        List<Notification> result = new ArrayList<>();
        if (user.isManager()) {
            return result;
        }
        for (Promotion p : promotions) {
            boolean mine = p.coordinatorId() != null && p.coordinatorId() == user.id();
            boolean upcoming = p.status() == PromotionStatus.PLANIRANA && !p.date().isBefore(today);
            if (!mine || !upcoming) {
                continue;
            }
            String label = p.title() + " (" + DATE.format(p.date()) + ")";
            if (p.date().equals(today)) {
                result.add(new Notification("Promocija je danas: " + label, p.id()));
            } else if (p.date().equals(today.plusDays(1))) {
                result.add(new Notification("Promocija je sutra: " + label, p.id()));
            } else {
                result.add(new Notification("Dodijeljena vam je promocija: " + label, p.id()));
            }
        }
        return result;
    }
}