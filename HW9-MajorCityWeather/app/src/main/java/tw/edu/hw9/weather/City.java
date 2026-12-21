package tw.edu.hw9.weather;

final class City {
    final String label;
    final double lat;
    final double lon;

    private City(String label, double lat, double lon) {
        this.label = label;
        this.lat = lat;
        this.lon = lon;
    }

    // City center coordinates; for counties the instructor named a representative municipality.
    static final City[] ALL = {
        new City("台北市",25.0330,121.5654), new City("新北市",25.0170,121.4628),
        new City("桃園市",24.9937,121.3009), new City("新竹市",24.8138,120.9675),
        new City("苗栗縣（苗栗市）",24.5602,120.8214), new City("台中市",24.1477,120.6736),
        new City("彰化縣（彰化市）",24.0750,120.5444), new City("南投縣（南投市）",23.9103,120.6850),
        new City("雲林縣（斗六市）",23.7092,120.5439), new City("嘉義市",23.4801,120.4491),
        new City("台南市",22.9999,120.2270), new City("高雄市",22.6273,120.3014),
        new City("屏東縣（屏東市）",22.6760,120.4940), new City("宜蘭縣（宜蘭市）",24.7570,121.7530),
        new City("花蓮縣（花蓮市）",23.9911,121.6112), new City("台東縣（台東市）",22.7554,121.1505),
        new City("基隆市",25.1276,121.7392), new City("澎湖縣（馬公市）",23.5669,119.5783),
        new City("金門縣（金城鎮）",24.4340,118.3170), new City("連江縣（南竿）",26.1576,119.9470)
    };
}
