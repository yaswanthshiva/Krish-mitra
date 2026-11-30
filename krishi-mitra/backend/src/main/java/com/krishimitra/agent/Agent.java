package com.krishimitra.agent;

public interface Agent {
    AgentName name();
    AgentResult execute(AgentContext ctx);
}
