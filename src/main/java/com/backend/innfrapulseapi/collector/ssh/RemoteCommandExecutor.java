package com.backend.innfrapulseapi.collector.ssh;

import com.backend.innfrapulseapi.collector.model.CollectionCommand;
import com.backend.innfrapulseapi.collector.model.CommandResult;
import com.backend.innfrapulseapi.feature.server.model.Server;

public interface RemoteCommandExecutor {

    CommandResult execute(Server server, CollectionCommand command);
}
