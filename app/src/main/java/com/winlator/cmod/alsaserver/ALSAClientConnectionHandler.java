package com.winlator.cmod.alsaserver;

import com.winlator.cmod.xconnector.Client;
import com.winlator.cmod.xconnector.ConnectionHandler;

public class ALSAClientConnectionHandler implements ConnectionHandler {
    @Override
    public void handleNewConnection(Client client) {
        client.createIOStreams();
        ALSAClient alsaClient = new ALSAClient();
        client.setTag(alsaClient);
        com.winlator.cmod.agvn.AgvnAudioRest.opened(alsaClient); // AGVN
    }

    @Override
    public void handleConnectionShutdown(Client client) {
        com.winlator.cmod.agvn.AgvnAudioRest.closed((ALSAClient)client.getTag()); // AGVN
        ((ALSAClient)client.getTag()).release();
    }
}
