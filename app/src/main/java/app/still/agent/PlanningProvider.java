package app.still.agent;
/** Replace this adapter to support another model; no provider gets direct task-store access. */
public interface PlanningProvider { AgentPlan plan(PlanningContext context) throws Exception; }
