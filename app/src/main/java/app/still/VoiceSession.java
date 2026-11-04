package app.still;
/** Rejects duplicate results and late callbacks from a cancelled/replaced listening turn. */
final class VoiceSession{
 private int generation;private boolean active;
 int begin(){active=true;return ++generation;}
 boolean active(int token){return active&&token==generation;}
 boolean finish(int token){if(!active(token))return false;active=false;return true;}
 boolean acceptResult(int token,boolean recording,boolean closed){return recording&&!closed&&finish(token);}
 void cancel(){active=false;generation++;}
}
