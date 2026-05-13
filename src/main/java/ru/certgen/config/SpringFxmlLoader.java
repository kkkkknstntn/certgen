package ru.certgen.config;

import javafx.fxml.FXMLLoader;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * Интегрирует Spring с JavaFX FXMLLoader.
 * Контроллеры FXML создаются через Spring и могут использовать @Autowired.
 */
@Component
public class SpringFxmlLoader implements ApplicationContextAware {

    private ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.context = applicationContext;
    }

    /**
     * Создаёт FXMLLoader с фабрикой, использующей Spring-контекст.
     */
    public FXMLLoader load(String fxmlPath) {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
        loader.setControllerFactory(context::getBean);
        return loader;
    }
}