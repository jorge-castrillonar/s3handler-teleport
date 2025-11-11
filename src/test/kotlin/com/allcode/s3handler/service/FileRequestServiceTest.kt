package com.allcode.s3handler.service

import io.findify.s3mock.S3Mock
import org.junit.*
import org.junit.runner.RunWith
import org.mockito.*
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.SpyBean
import org.springframework.test.context.junit4.SpringRunner
import java.io.File

@RunWith(SpringRunner::class)
@SpringBootTest
class FileRequestServiceTest {

    companion object{

        val filesBase:String = "test-files"

        val defaultHeader = ("UPlayerID,FirstName,LastName,Birthdate,Sex,IsPlayer,IsCoach,IsLooking,EmailAddress," +
                "do_not_contact,PrimaryPhone,PrimaryCanText,SecondaryPhone,SecondaryCanText,City,State,ZipCode,ID," +
                "Waiver,Red_Card_Date").split(",").toTypedArray()

        var s3Mock = S3Mock.create(9002,"$filesBase")

        @BeforeClass @JvmStatic
        fun initApis(){
            s3Mock.start();
        }

        @AfterClass @JvmStatic
        fun stopApis(){
            s3Mock.shutdown();
        }
    }

    @SpyBean
    lateinit var subject:FileRequestService;

    @Before
    fun initMocks(){
        MockitoAnnotations.initMocks(this)
    }


    @Test
    fun downloadTemporalFile(){
        val result = this.subject.downloadTemporalFile("3.csv",null);
        Assert.assertNotNull(result);
        result!!.let(){
          assert(it.exists())
          assert(it.length() > 0)
          it.delete()
        }
    }

}