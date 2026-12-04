/*
 * Copyright 2026 InfAI (CC SES)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */


package org.infai.ses.senergy.operators.valuemapper;

import java.util.HashMap;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.infai.ses.senergy.models.DeviceMessageModel;
import org.infai.ses.senergy.models.InputMessageModel;
import org.infai.ses.senergy.models.MessageModel;
import org.infai.ses.senergy.operators.Config;
import org.infai.ses.senergy.operators.Helper;
import org.infai.ses.senergy.operators.Message;
import org.infai.ses.senergy.utils.ConfigProvider;
import org.junit.Assert;
import org.junit.Test;

public class ValuemapperCorrectionTest {

    private static final String CONFIG = "{\"inputTopics\":[{\"Name\":\"test\",\"FilterType\":\"DeviceId\"," +
            "\"FilterValue\":\"1\",\"Mappings\":[{\"Dest\":\"value\",\"Source\":\"value.reading.value\"}]}]}";

    private Message message(String json, boolean correction) throws Exception {
        ConfigProvider.setConfig(new Config(CONFIG));
        DeviceMessageModel device = new ObjectMapper().readValue(json, DeviceMessageModel.class);
        InputMessageModel input = Helper.deviceToInputMessageModel(device, "test");
        if (correction) {
            input.setCorrectionTime("2020-01-01T00:10:00Z");
        }
        MessageModel model = new MessageModel();
        model.putMessage("test", input);
        Message message = new Message();
        op.configMessage(message);
        message.setMessage(model);
        return message;
    }

    private static String value(Object v) {
        return "{\"device_id\":\"1\",\"service_id\":\"s\",\"value\":{\"reading\":{\"value\":" + v + "}}}";
    }

    private static String correction(Object v, Object previous) {
        return "{\"device_id\":\"1\",\"service_id\":\"s\",\"value\":" + (v == null ? "null" : "{\"reading\":{\"value\":" + v + "}}")
                + ",\"correction\":{" + (previous == null ? "" : "\"previous\":{\"reading\":{\"value\":" + previous + "}},") + "\"source\":\"test\"}}";
    }

    private final Valuemapper op = new Valuemapper(new HashMap<>(java.util.Map.of(1, 10)), new IntervalRule[0]);

    @Test
    public void correctionSendsNothing() throws Exception {
        Message m = message(correction(1, 1), true);
        op.correct(m);
        Assert.assertTrue(m.getMessage().getOutputMessage().getAnalytics().isEmpty());
        Assert.assertNull(m.getMessage().getOutputMessage().getCorrection());
        Message d = message(correction(null, 1), true);
        op.correct(d);
        Assert.assertTrue(d.getMessage().getOutputMessage().getAnalytics().isEmpty());
        Assert.assertNull(d.getMessage().getOutputMessage().getCorrection());
    }

    @Test
    public void normalValueIsStillMapped() throws Exception {
        Message m = message(value(1), false);
        op.run(m);
        Assert.assertEquals(10, m.getMessage().getOutputMessage().getAnalytics().get("value"));
    }
}
