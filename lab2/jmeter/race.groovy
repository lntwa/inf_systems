import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.http.*
import java.time.Duration
import java.util.concurrent.*

def base = props.getProperty('base', 'http://localhost:8080') + '/api/'
def client = HttpClient.newHttpClient()
def runId = 'test-' + UUID.randomUUID()
def report = []
def call = { String user, String method, String path, data = null ->
    String password = props.getProperty(user, user + '-demo')
    String token = (user + ':' + password).getBytes('UTF-8').encodeBase64().toString()
    String type = 'application/json'
    String body = data == null ? '' : JsonOutput.toJson(data)
    if (path == 'imports' && method == 'POST') {
        type = 'multipart/form-data; boundary=BandBoundary'
        body = '--BandBoundary\r\nContent-Disposition: form-data; name="file"; filename="bands.json"\r\n' +
               'Content-Type: application/json\r\n\r\n' + body + '\r\n--BandBoundary--\r\n'
    }
    def request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(20))
        .header('Authorization', 'Basic ' + token).header('Content-Type', type)
        .method(method, HttpRequest.BodyPublishers.ofString(body)).build()
    def response = client.send(request, HttpResponse.BodyHandlers.ofString())
    [code:response.statusCode(), data:response.body() ? new JsonSlurper().parseText(response.body()) : null]
}
def expect = { result, status ->
    assert result.code == status : "Expected $status, received $result"
    result.data
}
def pool = Executors.newFixedThreadPool(2)
def race = { label, expected, action ->
    def gate = new CyclicBarrier(2)
    def jobs = [1,2].collect { n ->
        pool.submit({
            gate.await(10, TimeUnit.SECONDS)
            action('user' + n, n)
        } as Callable)
    }
    def results = jobs.collect { it.get(35, TimeUnit.SECONDS) }
    def codes = results*.code.sort()
    report << "$label $codes"
    assert codes == expected : "$label $results"
    results
}
try {
    def coords = expect(call('user1','POST','coordinates',[x:12,y:15]),201)
    def person = expect(call('user1','POST','persons',[name:runId]),201)
    def band = [name:runId, coordinatesId:coords.id, frontManId:person.id,
                genre:'SOUL', singlesCount:1, albumsCount:1, description:'initial']
    def created = race('create',[201,409]) { u,n ->
        call(u,'POST','bands',band + [name:n == 1 ? runId : ' ' + runId.toUpperCase() + ' '])
    }
    def first = created.find { it.code == 201 }.data
    def path = 'bands/' + first.id
    def updates = race('update',[200,409]) { u,n ->
        call(u,'PUT',path + '?version=' + first.version,band + [description:'edit' + n])
    }
    def current = expect(call('user1','GET',path),200)
    assert current.description == updates.find { it.code == 200 }.data.description
    assert current.version == first.version + 1
    race('delete',[204,404]) { u,n ->
        call(u,'DELETE',path + '?version=' + current.version)
    }
    expect(call('user2','GET',path),404)
    def row = [name:runId, coordinates:[x:1,y:2], frontMan:[name:runId + '-singer'],
               genre:'SOUL', singlesCount:1, albumsCount:2, description:'import']
    def imports = race('import',[200,409]) { u,n ->
        call(u,'POST','imports',[row + [name:runId + '-private' + n], row])
    }
    def winner = imports.findIndexOf { it.code == 200 } + 1
    def success = imports[winner-1].data
    assert success.added == 2
    def search = { expect(call('user1','GET','bands?name=' + runId),200).content }
    assert search()*.name.sort() == [runId, runId + '-private' + winner]
    expect(call('user1','POST','imports',[row + [name:runId + '-rollback'],
            row + [name:runId + '-invalid',coordinates:[x:171,y:2]]]),400)
    assert search().size() == 2
    assert expect(call('user1','GET','persons'),200).count { it.name == row.frontMan.name } == 2
    def all = expect(call('admin','GET','imports'),200)
    assert all.any { it.id == success.id && it.username == 'user' + winner && it.added == 2 && it.status == 'SUCCESS' }
    ['user1','user2'].each { u ->
        def own = expect(call(u,'GET','imports'),200)
        assert own.every { it.username == u }
        assert own*.id == all.findAll { it.username == u }*.id
    }
    assert all[0].status == 'FAILED' && all[0].added == null
    report << 'rollback and permissions OK'
    SampleResult.setResponseData(report.join('\n'), 'UTF-8')
    log.info(report.join('\n'))
} catch (AssertionError failure) {
    throw new IllegalStateException(failure.message, failure)
} finally {
    pool.shutdownNow()
}
