package me.timesLimitedShop.utils;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

import com.xigua.cumulus.util.FormImage;

@EnableAsync
public class ConfigReadUtil {
	@Async
	public static FormImage.Type getImageTypeFromStr(String configStr) {
        FormImage.Type formImageType;
        if ("URL".equalsIgnoreCase(configStr)) {
        	formImageType = FormImage.Type.URL;
        } else if ("PATH".equalsIgnoreCase(configStr)) {
        	formImageType = FormImage.Type.PATH;
        } else {
        	formImageType = null;
        }
        return formImageType;
	}

}
