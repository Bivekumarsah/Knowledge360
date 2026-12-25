package com.knowledge360.rapidfire;
final class BellAudio {
 static short[] make(int rate,boolean reveal){double[][] tones=reveal?new double[][]{{1318.51,.43,.32,0},{1975.53,.11,.23,0},{1567.98,.22,.29,.075}}:new double[][]{{1567.98,.65,.22,0},{2351.97,.20,.14,0},{3135.96,.07,.09,0}};short[] out=new short[(int)(rate*(reveal?.38:.24))];for(int i=0;i<out.length;i++){double sum=0;for(double[] tone:tones){double t=i/(double)rate-tone[3];if(t<0||t>=tone[2])continue;double gain=t<.004?.0001*Math.pow(tone[1]/.0001,t/.004):tone[1]*Math.pow(.0001/tone[1],(t-.004)/(tone[2]-.004));sum+=gain*Math.sin(2*Math.PI*tone[0]*t);}out[i]=(short)Math.max(-32768,Math.min(32767,Math.round(sum*32767)));}return out;}
 static void mix(short[] dest,short[] src,int offset){for(int i=0;i<src.length&&i+offset<dest.length;i++)dest[i+offset]=(short)Math.max(-32768,Math.min(32767,dest[i+offset]+src[i]));}
}
